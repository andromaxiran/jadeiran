package com.example.engine

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.GLSurfaceView
import android.os.Process
import android.util.Log
import android.view.TextureView
import java.util.concurrent.atomic.AtomicBoolean
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface
import javax.microedition.khronos.opengles.GL10

/**
 * Hardware-composited TextureView backed by an EGL10 / OpenGL ES 2.0 render thread.
 * Unlike GLSurfaceView (SurfaceView), TextureView never stalls ViewRootImpl's SurfaceSyncGroup
 * during activity startup or Compose navigation transitions.
 */
class GLTextureView(
    context: Context,
    private val renderer: GLSurfaceView.Renderer,
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var renderThread: RenderThread? = null
    private val isPaused = AtomicBoolean(false)
    private var pendingStart: Runnable? = null

    init {
        isOpaque = true
        surfaceTextureListener = this
    }

    fun onResume() {
        isPaused.set(false)
        renderThread?.resumeRendering()
        if (isAvailable && renderThread == null) {
            surfaceTexture?.let { scheduleStart(it, width, height) }
        }
    }

    fun onPause() {
        isPaused.set(true)
        cancelPendingStart()
        renderThread?.pauseRendering()
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        scheduleStart(surface, width, height)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        val thread = renderThread
        if (thread != null) {
            thread.onResize(width, height)
        } else if (isAvailable && !isPaused.get()) {
            scheduleStart(surface, width, height)
        }
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        cancelPendingStart()
        stopThread()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        cancelPendingStart()
        stopThread()
        super.onDetachedFromWindow()
    }

    private fun scheduleStart(surface: SurfaceTexture, width: Int, height: Int) {
        cancelPendingStart()
        // Defer EGL context & shader creation briefly so ViewRootImpl's initial SurfaceSyncGroup completes immediately
        val task = Runnable {
            pendingStart = null
            if (!isPaused.get() && isAvailable && isAttachedToWindow) {
                startThread(surface, width, height)
            }
        }
        pendingStart = task
        postDelayed(task, 180L)
    }

    private fun cancelPendingStart() {
        pendingStart?.let {
            removeCallbacks(it)
            pendingStart = null
        }
    }

    private fun startThread(surface: SurfaceTexture, width: Int, height: Int) {
        stopThread()
        val thread = RenderThread(surface, width, height, renderer, isPaused)
        renderThread = thread
        thread.start()
    }

    private fun stopThread() {
        val thread = renderThread ?: return
        renderThread = null
        thread.requestExitAndWait()
    }

    private class RenderThread(
        private val surfaceTexture: SurfaceTexture,
        @Volatile private var viewWidth: Int,
        @Volatile private var viewHeight: Int,
        private val renderer: GLSurfaceView.Renderer,
        private val pausedFlag: AtomicBoolean,
    ) : Thread("GLTextureRenderThread") {

        private val lock = Object()
        @Volatile private var shouldExit = false
        @Volatile private var sizeChanged = true

        private var egl: EGL10? = null
        private var eglDisplay: EGLDisplay = EGL10.EGL_NO_DISPLAY
        private var eglContext: EGLContext = EGL10.EGL_NO_CONTEXT
        private var eglSurface: EGLSurface = EGL10.EGL_NO_SURFACE
        private var eglConfig: EGLConfig? = null

        fun onResize(width: Int, height: Int) {
            synchronized(lock) {
                viewWidth = width
                viewHeight = height
                sizeChanged = true
                lock.notifyAll()
            }
        }

        fun pauseRendering() {
            synchronized(lock) {
                lock.notifyAll()
            }
        }

        fun resumeRendering() {
            synchronized(lock) {
                lock.notifyAll()
            }
        }

        fun requestExitAndWait() {
            synchronized(lock) {
                shouldExit = true
                lock.notifyAll()
            }
            try {
                // Keep UI thread responsive during screen transitions
                join(120)
            } catch (_: InterruptedException) {
                currentThread().interrupt()
            }
        }

        override fun run() {
            try {
                Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT + Process.THREAD_PRIORITY_LESS_FAVORABLE)
            } catch (_: Throwable) {
            }

            if (!initEgl()) {
                cleanupEgl()
                return
            }

            try {
                if (shouldExit) return
                val gl = eglContext.gl as? GL10
                renderer.onSurfaceCreated(gl, eglConfig)
                if (shouldExit) return

                while (true) {
                    synchronized(lock) {
                        while (!shouldExit && (pausedFlag.get() || viewWidth <= 0 || viewHeight <= 0)) {
                            try {
                                lock.wait(200)
                            } catch (_: InterruptedException) {
                                return
                            }
                        }
                        if (shouldExit) break
                    }

                    val frameStart = System.nanoTime()

                    if (sizeChanged) {
                        sizeChanged = false
                        renderer.onSurfaceChanged(gl, viewWidth, viewHeight)
                    }

                    renderer.onDrawFrame(gl)
                    if (shouldExit) break

                    val eglInst = egl ?: break
                    if (!eglInst.eglSwapBuffers(eglDisplay, eglSurface)) {
                        val err = eglInst.eglGetError()
                        if (err != EGL10.EGL_SUCCESS) {
                            Log.w("GLTextureView", "eglSwapBuffers error: $err")
                        }
                    }

                    // Always yield briefly so software GPU/compositor never starves UI SurfaceSyncGroup
                    val elapsedMs = (System.nanoTime() - frameStart) / 1_000_000L
                    val sleepMs = (16L - elapsedMs).coerceAtLeast(4L)
                    try {
                        sleep(sleepMs)
                    } catch (_: InterruptedException) {
                        break
                    }
                }
            } catch (t: Throwable) {
                Log.e("GLTextureView", "Render loop error", t)
            } finally {
                cleanupEgl()
            }
        }

        private fun initEgl(): Boolean {
            return try {
                val eglInst = EGLContext.getEGL() as EGL10
                egl = eglInst
                eglDisplay = eglInst.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
                if (eglDisplay === EGL10.EGL_NO_DISPLAY) return false

                val version = IntArray(2)
                if (!eglInst.eglInitialize(eglDisplay, version)) return false

                val configAttribs = intArrayOf(
                    EGL10.EGL_RENDERABLE_TYPE, 4, // EGL_OPENGL_ES2_BIT
                    EGL10.EGL_RED_SIZE, 8,
                    EGL10.EGL_GREEN_SIZE, 8,
                    EGL10.EGL_BLUE_SIZE, 8,
                    EGL10.EGL_ALPHA_SIZE, 0,
                    EGL10.EGL_DEPTH_SIZE, 16,
                    EGL10.EGL_STENCIL_SIZE, 0,
                    EGL10.EGL_NONE,
                )
                val configs = arrayOfNulls<EGLConfig>(1)
                val numConfigs = IntArray(1)
                if (!eglInst.eglChooseConfig(eglDisplay, configAttribs, configs, 1, numConfigs) || numConfigs[0] == null) {
                    // Fallback without strict RGB888 requirement
                    val fallback = intArrayOf(
                        EGL10.EGL_RENDERABLE_TYPE, 4,
                        EGL10.EGL_DEPTH_SIZE, 16,
                        EGL10.EGL_NONE,
                    )
                    if (!eglInst.eglChooseConfig(eglDisplay, fallback, configs, 1, numConfigs) || numConfigs[0] == null) {
                        return false
                    }
                }
                eglConfig = configs[0]

                val contextAttribs = intArrayOf(0x3098, 2, EGL10.EGL_NONE) // EGL_CONTEXT_CLIENT_VERSION = 2
                eglContext = eglInst.eglCreateContext(eglDisplay, eglConfig, EGL10.EGL_NO_CONTEXT, contextAttribs)
                if (eglContext === EGL10.EGL_NO_CONTEXT) return false

                eglSurface = eglInst.eglCreateWindowSurface(eglDisplay, eglConfig, surfaceTexture, null)
                if (eglSurface === EGL10.EGL_NO_SURFACE) return false

                eglInst.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)
            } catch (t: Throwable) {
                Log.e("GLTextureView", "EGL init failed", t)
                false
            }
        }

        private fun cleanupEgl() {
            val eglInst = egl ?: return
            try {
                if (eglDisplay !== EGL10.EGL_NO_DISPLAY) {
                    eglInst.eglMakeCurrent(
                        eglDisplay,
                        EGL10.EGL_NO_SURFACE,
                        EGL10.EGL_NO_SURFACE,
                        EGL10.EGL_NO_CONTEXT,
                    )
                    if (eglSurface !== EGL10.EGL_NO_SURFACE) {
                        eglInst.eglDestroySurface(eglDisplay, eglSurface)
                    }
                    if (eglContext !== EGL10.EGL_NO_CONTEXT) {
                        eglInst.eglDestroyContext(eglDisplay, eglContext)
                    }
                    eglInst.eglTerminate(eglDisplay)
                }
            } catch (_: Throwable) {
            } finally {
                eglSurface = EGL10.EGL_NO_SURFACE
                eglContext = EGL10.EGL_NO_CONTEXT
                eglDisplay = EGL10.EGL_NO_DISPLAY
            }
        }
    }
}
