package kim.der.relaycn.rwframework.desktop

import kim.der.relaycn.asm.api.annotation.*
import kim.der.relaycn.rwframework.GameGL

/** 原版 1.15 游戏和 Slick 中使用可移植 GL 操作的类。 */
@AsmMixin(targets = [
    "com/corrodinggames/rts/java/e",
    "org/newdawn/slick/AppletGameContainer\$Container",
    "org/newdawn/slick/opengl/pbuffer/FBOGraphics",
    "org/newdawn/slick/opengl/pbuffer/PBufferGraphics",
    "org/newdawn/slick/opengl/pbuffer/PBufferUniqueGraphics",
    "org/newdawn/slick/opengl/renderer/ImmediateModeOGLRenderer",
    "org/newdawn/slick/opengl/renderer/VAOGLRenderer",
    "org/newdawn/slick/opengl/renderer/VBORenderer",
    "org/newdawn/slick/tests/DistanceFieldTest",
    "org/newdawn/slick/tests/SlickCallableTest",
    "org/newdawn/slick/tests/TestUtils",
])
@RedirectAllMethods
object DesktopRenderMixin {
    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glBindTexture(II)V"))
    fun glBindTexture(target: Int, texture: Int) = GameGL.glBindTexture(target, texture)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glBlendFunc(II)V"))
    fun glBlendFunc(sfactor: Int, dfactor: Int) = GameGL.glBlendFunc(sfactor, dfactor)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glClear(I)V"))
    fun glClear(mask: Int) = GameGL.glClear(mask)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glClearColor(FFFF)V"))
    fun glClearColor(red: Float, green: Float, blue: Float, alpha: Float) = GameGL.glClearColor(red, green, blue, alpha)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glColorMask(ZZZZ)V"))
    fun glColorMask(red: Boolean, green: Boolean, blue: Boolean, alpha: Boolean) = GameGL.glColorMask(red, green, blue, alpha)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glDepthMask(Z)V"))
    fun glDepthMask(enabled: Boolean) = GameGL.glDepthMask(enabled)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glDepthFunc(I)V"))
    fun glDepthFunc(func: Int) = GameGL.glDepthFunc(func)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glDisable(I)V"))
    fun glDisable(cap: Int) = GameGL.glDisable(cap)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glDrawArrays(III)V"))
    fun glDrawArrays(mode: Int, first: Int, count: Int) = GameGL.glDrawArrays(mode, first, count)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glEnable(I)V"))
    fun glEnable(cap: Int) = GameGL.glEnable(cap)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glFinish()V"))
    fun glFinish() = GameGL.glFinish()

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glFlush()V"))
    fun glFlush() = GameGL.glFlush()

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glGetError()I"))
    fun glGetError(): Int = GameGL.glGetError()

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glHint(II)V"))
    fun glHint(target: Int, mode: Int) = GameGL.glHint(target, mode)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glLineWidth(F)V"))
    fun glLineWidth(width: Float) = GameGL.glLineWidth(width)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glPixelStorei(II)V"))
    fun glPixelStorei(pname: Int, param: Int) = GameGL.glPixelStorei(pname, param)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glScissor(IIII)V"))
    fun glScissor(x: Int, y: Int, width: Int, height: Int) = GameGL.glScissor(x, y, width, height)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glTexParameterf(IIF)V"))
    fun glTexParameterf(target: Int, pname: Int, param: Float) = GameGL.glTexParameterf(target, pname, param)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glTexParameteri(III)V"))
    fun glTexParameteri(target: Int, pname: Int, param: Int) = GameGL.glTexParameteri(target, pname, param)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL11.glViewport(IIII)V"))
    fun glViewport(x: Int, y: Int, width: Int, height: Int) = GameGL.glViewport(x, y, width, height)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL13.glActiveTexture(I)V"))
    fun glActiveTexture(texture: Int) = GameGL.glActiveTexture(texture)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL14.glBlendColor(FFFF)V"))
    fun glBlendColor(red: Float, green: Float, blue: Float, alpha: Float) = GameGL.glBlendColor(red, green, blue, alpha)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL14.glBlendFuncSeparate(IIII)V"))
    fun glBlendFuncSeparate(srcRGB: Int, dstRGB: Int, srcAlpha: Int, dstAlpha: Int) = GameGL.glBlendFuncSeparate(srcRGB, dstRGB, srcAlpha, dstAlpha)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL15.glBindBuffer(II)V"))
    fun glBindBuffer(target: Int, buffer: Int) = GameGL.glBindBuffer(target, buffer)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glAttachShader(II)V"))
    fun glAttachShader(program: Int, shader: Int) = GameGL.glAttachShader(program, shader)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glCompileShader(I)V"))
    fun glCompileShader(shader: Int) = GameGL.glCompileShader(shader)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glCreateProgram()I"))
    fun glCreateProgram(): Int = GameGL.glCreateProgram()

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glCreateShader(I)I"))
    fun glCreateShader(type: Int): Int = GameGL.glCreateShader(type)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glDeleteProgram(I)V"))
    fun glDeleteProgram(program: Int) = GameGL.glDeleteProgram(program)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glDeleteShader(I)V"))
    fun glDeleteShader(shader: Int) = GameGL.glDeleteShader(shader)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glDisableVertexAttribArray(I)V"))
    fun glDisableVertexAttribArray(index: Int) = GameGL.glDisableVertexAttribArray(index)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glEnableVertexAttribArray(I)V"))
    fun glEnableVertexAttribArray(index: Int) = GameGL.glEnableVertexAttribArray(index)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glLinkProgram(I)V"))
    fun glLinkProgram(program: Int) = GameGL.glLinkProgram(program)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glUniform1f(IF)V"))
    fun glUniform1f(location: Int, x: Float) = GameGL.glUniform1f(location, x)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glUniform1i(II)V"))
    fun glUniform1i(location: Int, x: Int) = GameGL.glUniform1i(location, x)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glUniform2f(IFF)V"))
    fun glUniform2f(location: Int, x: Float, y: Float) = GameGL.glUniform2f(location, x, y)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glUniform4f(IFFFF)V"))
    fun glUniform4f(location: Int, x: Float, y: Float, z: Float, w: Float) = GameGL.glUniform4f(location, x, y, z, w)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL20.glUseProgram(I)V"))
    fun glUseProgram(program: Int) = GameGL.glUseProgram(program)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL30.glBindFramebuffer(II)V"))
    fun glBindFramebuffer(target: Int, framebuffer: Int) = GameGL.glBindFramebuffer(target, framebuffer)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL30.glCheckFramebufferStatus(I)I"))
    fun glCheckFramebufferStatus(target: Int): Int = GameGL.glCheckFramebufferStatus(target)

    @JvmStatic
    @Group(name = "render", min = 1)
    @Redirect(at = At(InjectionPoint.INVOKE, target = "org/lwjgl/opengl/GL30.glFramebufferTexture2D(IIIII)V"))
    fun glFramebufferTexture2D(target: Int, attachment: Int, textarget: Int, texture: Int, level: Int) = GameGL.glFramebufferTexture2D(target, attachment, textarget, texture, level)
}
