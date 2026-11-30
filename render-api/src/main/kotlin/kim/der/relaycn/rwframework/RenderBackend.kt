package kim.der.relaycn.rwframework

/** 回调运行在游戏当前的 GL 上下文线程上。参数和返回值沿用原版 GL 调用约定。 */
interface RenderBackend {
    fun glBindTexture(target: Int, texture: Int)
    fun glBlendFunc(sfactor: Int, dfactor: Int)
    fun glClear(mask: Int)
    fun glClearColor(red: Float, green: Float, blue: Float, alpha: Float)
    fun glColorMask(red: Boolean, green: Boolean, blue: Boolean, alpha: Boolean)
    fun glDepthMask(enabled: Boolean)
    fun glDepthFunc(func: Int)
    fun glDisable(cap: Int)
    fun glDrawArrays(mode: Int, first: Int, count: Int)
    fun glEnable(cap: Int)
    fun glFinish()
    fun glFlush()
    fun glGetError(): Int
    fun glHint(target: Int, mode: Int)
    fun glLineWidth(width: Float)
    fun glPixelStorei(pname: Int, param: Int)
    fun glScissor(x: Int, y: Int, width: Int, height: Int)
    fun glTexParameterf(target: Int, pname: Int, param: Float)
    fun glTexParameteri(target: Int, pname: Int, param: Int)
    fun glViewport(x: Int, y: Int, width: Int, height: Int)
    fun glActiveTexture(texture: Int)
    fun glBlendColor(red: Float, green: Float, blue: Float, alpha: Float)
    fun glBlendFuncSeparate(srcRGB: Int, dstRGB: Int, srcAlpha: Int, dstAlpha: Int)
    fun glBindBuffer(target: Int, buffer: Int)
    fun glAttachShader(program: Int, shader: Int)
    fun glCompileShader(shader: Int)
    fun glCreateProgram(): Int
    fun glCreateShader(type: Int): Int
    fun glDeleteProgram(program: Int)
    fun glDeleteShader(shader: Int)
    fun glDisableVertexAttribArray(index: Int)
    fun glEnableVertexAttribArray(index: Int)
    fun glLinkProgram(program: Int)
    fun glUniform1f(location: Int, x: Float)
    fun glUniform1i(location: Int, x: Int)
    fun glUniform2f(location: Int, x: Float, y: Float)
    fun glUniform4f(location: Int, x: Float, y: Float, z: Float, w: Float)
    fun glUseProgram(program: Int)
    fun glBindFramebuffer(target: Int, framebuffer: Int)
    fun glCheckFramebufferStatus(target: Int): Int
    fun glFramebufferTexture2D(target: Int, attachment: Int, textarget: Int, texture: Int, level: Int)
}
