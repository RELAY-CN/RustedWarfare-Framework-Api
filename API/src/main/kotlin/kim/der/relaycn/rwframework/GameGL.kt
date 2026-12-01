package kim.der.relaycn.rwframework

import java.util.ServiceLoader

/** 已改写的 JVM 和 DEX 调用共同使用这些静态入口，每个发行包提供一个后端。 */
object GameGL {
    val backend: RenderBackend = ServiceLoader.load(RenderBackend::class.java, RenderBackend::class.java.classLoader).single()

    @JvmStatic
    fun glBindTexture(target: Int, texture: Int) = backend.glBindTexture(target, texture)

    @JvmStatic
    fun glBlendFunc(sfactor: Int, dfactor: Int) = backend.glBlendFunc(sfactor, dfactor)

    @JvmStatic
    fun glClear(mask: Int) = backend.glClear(mask)

    @JvmStatic
    fun glClearColor(red: Float, green: Float, blue: Float, alpha: Float) = backend.glClearColor(red, green, blue, alpha)

    @JvmStatic
    fun glColorMask(red: Boolean, green: Boolean, blue: Boolean, alpha: Boolean) = backend.glColorMask(red, green, blue, alpha)

    @JvmStatic
    fun glDepthMask(enabled: Boolean) = backend.glDepthMask(enabled)

    @JvmStatic
    fun glDepthFunc(func: Int) = backend.glDepthFunc(func)

    @JvmStatic
    fun glDisable(cap: Int) = backend.glDisable(cap)

    @JvmStatic
    fun glDrawArrays(mode: Int, first: Int, count: Int) = backend.glDrawArrays(mode, first, count)

    @JvmStatic
    fun glEnable(cap: Int) = backend.glEnable(cap)

    @JvmStatic
    fun glFinish() = backend.glFinish()

    @JvmStatic
    fun glFlush() = backend.glFlush()

    @JvmStatic
    fun glGetError(): Int = backend.glGetError()

    @JvmStatic
    fun glHint(target: Int, mode: Int) = backend.glHint(target, mode)

    @JvmStatic
    fun glLineWidth(width: Float) = backend.glLineWidth(width)

    @JvmStatic
    fun glPixelStorei(pname: Int, param: Int) = backend.glPixelStorei(pname, param)

    @JvmStatic
    fun glScissor(x: Int, y: Int, width: Int, height: Int) = backend.glScissor(x, y, width, height)

    @JvmStatic
    fun glTexParameterf(target: Int, pname: Int, param: Float) = backend.glTexParameterf(target, pname, param)

    @JvmStatic
    fun glTexParameteri(target: Int, pname: Int, param: Int) = backend.glTexParameteri(target, pname, param)

    @JvmStatic
    fun glViewport(x: Int, y: Int, width: Int, height: Int) = backend.glViewport(x, y, width, height)

    @JvmStatic
    fun glActiveTexture(texture: Int) = backend.glActiveTexture(texture)

    @JvmStatic
    fun glBlendColor(red: Float, green: Float, blue: Float, alpha: Float) = backend.glBlendColor(red, green, blue, alpha)

    @JvmStatic
    fun glBlendFuncSeparate(srcRGB: Int, dstRGB: Int, srcAlpha: Int, dstAlpha: Int) = backend.glBlendFuncSeparate(srcRGB, dstRGB, srcAlpha, dstAlpha)

    @JvmStatic
    fun glBindBuffer(target: Int, buffer: Int) = backend.glBindBuffer(target, buffer)

    @JvmStatic
    fun glAttachShader(program: Int, shader: Int) = backend.glAttachShader(program, shader)

    @JvmStatic
    fun glCompileShader(shader: Int) = backend.glCompileShader(shader)

    @JvmStatic
    fun glCreateProgram(): Int = backend.glCreateProgram()

    @JvmStatic
    fun glCreateShader(type: Int): Int = backend.glCreateShader(type)

    @JvmStatic
    fun glDeleteProgram(program: Int) = backend.glDeleteProgram(program)

    @JvmStatic
    fun glDeleteShader(shader: Int) = backend.glDeleteShader(shader)

    @JvmStatic
    fun glDisableVertexAttribArray(index: Int) = backend.glDisableVertexAttribArray(index)

    @JvmStatic
    fun glEnableVertexAttribArray(index: Int) = backend.glEnableVertexAttribArray(index)

    @JvmStatic
    fun glLinkProgram(program: Int) = backend.glLinkProgram(program)

    @JvmStatic
    fun glUniform1f(location: Int, x: Float) = backend.glUniform1f(location, x)

    @JvmStatic
    fun glUniform1i(location: Int, x: Int) = backend.glUniform1i(location, x)

    @JvmStatic
    fun glUniform2f(location: Int, x: Float, y: Float) = backend.glUniform2f(location, x, y)

    @JvmStatic
    fun glUniform4f(location: Int, x: Float, y: Float, z: Float, w: Float) = backend.glUniform4f(location, x, y, z, w)

    @JvmStatic
    fun glUseProgram(program: Int) = backend.glUseProgram(program)

    @JvmStatic
    fun glBindFramebuffer(target: Int, framebuffer: Int) = backend.glBindFramebuffer(target, framebuffer)

    @JvmStatic
    fun glCheckFramebufferStatus(target: Int): Int = backend.glCheckFramebufferStatus(target)

    @JvmStatic
    fun glFramebufferTexture2D(target: Int, attachment: Int, textarget: Int, texture: Int, level: Int) = backend.glFramebufferTexture2D(target, attachment, textarget, texture, level)
}
