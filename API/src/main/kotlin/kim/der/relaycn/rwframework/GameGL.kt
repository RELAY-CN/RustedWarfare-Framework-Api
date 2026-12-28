package kim.der.relaycn.rwframework

import java.util.ServiceLoader

/** 已改写的 JVM 和 DEX 调用共同使用这些静态入口，每个发行包提供一个后端。 */
object GameGL : GameRenderer.WithBackend {
    /**
     * 由 API 类加载器发现的唯一渲染后端，首次初始化时创建。
     *
     * 发行包必须恰好注册一个实现；零个或多个实现导致对象初始化失败，不尝试其他后端。
     */
    override val backend: RenderBackend = ServiceLoader.load(RenderBackend::class.java, RenderBackend::class.java.classLoader).single()

    /**
     * 委托当前后端执行 [RenderBackend.glBindTexture]，参数、返回值与线程约束同该方法。
     *
     * @param target 纹理绑定目标枚举
     * @param texture 纹理句柄，0 表示解除绑定
     */
    @JvmStatic
    fun glBindTexture(target: Int, texture: Int) = backend.glBindTexture(target, texture)

    /**
     * 委托当前后端执行 [RenderBackend.glBlendFunc]，参数、返回值与线程约束同该方法。
     *
     * @param sfactor 源颜色混合因子
     * @param dfactor 目标颜色混合因子
     */
    @JvmStatic
    fun glBlendFunc(sfactor: Int, dfactor: Int) = backend.glBlendFunc(sfactor, dfactor)

    /**
     * 委托当前后端执行 [RenderBackend.glClear]，参数、返回值与线程约束同该方法。
     *
     * @param mask 颜色、深度或模板缓冲位的组合
     */
    @JvmStatic
    fun glClear(mask: Int) = backend.glClear(mask)

    /**
     * 委托当前后端执行 [RenderBackend.glClearColor]，参数、返回值与线程约束同该方法。
     *
     * @param red 红通道
     * @param green 绿通道
     * @param blue 蓝通道
     * @param alpha 透明度
     */
    @JvmStatic
    fun glClearColor(red: Float, green: Float, blue: Float, alpha: Float) = backend.glClearColor(red, green, blue, alpha)

    /**
     * 委托当前后端执行 [RenderBackend.glColorMask]，参数、返回值与线程约束同该方法。
     *
     * @param red 是否写红通道
     * @param green 是否写绿通道
     * @param blue 是否写蓝通道
     * @param alpha 是否写透明度
     */
    @JvmStatic
    fun glColorMask(red: Boolean, green: Boolean, blue: Boolean, alpha: Boolean) = backend.glColorMask(red, green, blue, alpha)

    /**
     * 委托当前后端执行 [RenderBackend.glDepthMask]，参数、返回值与线程约束同该方法。
     *
     * @param enabled 是否允许更新深度缓冲
     */
    @JvmStatic
    fun glDepthMask(enabled: Boolean) = backend.glDepthMask(enabled)

    /**
     * 委托当前后端执行 [RenderBackend.glDepthFunc]，参数、返回值与线程约束同该方法。
     *
     * @param func 深度比较枚举
     */
    @JvmStatic
    fun glDepthFunc(func: Int) = backend.glDepthFunc(func)

    /**
     * 委托当前后端执行 [RenderBackend.glDisable]，参数、返回值与线程约束同该方法。
     *
     * @param cap 能力枚举
     */
    @JvmStatic
    fun glDisable(cap: Int) = backend.glDisable(cap)

    /**
     * 委托当前后端执行 [RenderBackend.glDrawArrays]，参数、返回值与线程约束同该方法。
     *
     * @param mode 图元类型
     * @param first 首个顶点索引
     * @param count 读取的顶点数量
     */
    @JvmStatic
    fun glDrawArrays(mode: Int, first: Int, count: Int) = backend.glDrawArrays(mode, first, count)

    /**
     * 委托当前后端执行 [RenderBackend.glEnable]，参数、返回值与线程约束同该方法。
     *
     * @param cap 能力枚举
     */
    @JvmStatic
    fun glEnable(cap: Int) = backend.glEnable(cap)

    /**
     * 委托当前后端执行 [RenderBackend.glFinish]，参数、返回值与线程约束同该方法。
     */
    @JvmStatic
    fun glFinish() = backend.glFinish()

    /**
     * 委托当前后端执行 [RenderBackend.glFlush]，参数、返回值与线程约束同该方法。
     */
    @JvmStatic
    fun glFlush() = backend.glFlush()

    /**
     * 委托当前后端执行 [RenderBackend.glGetError]，参数、返回值与线程约束同该方法。
     *
     * @return GL 错误枚举，无错误时为 GL_NO_ERROR
     */
    @JvmStatic
    fun glGetError(): Int = backend.glGetError()

    /**
     * 委托当前后端执行 [RenderBackend.glHint]，参数、返回值与线程约束同该方法。
     *
     * @param target 提示目标枚举
     * @param mode 提示模式枚举
     */
    @JvmStatic
    fun glHint(target: Int, mode: Int) = backend.glHint(target, mode)

    /**
     * 委托当前后端执行 [RenderBackend.glLineWidth]，参数、返回值与线程约束同该方法。
     *
     * @param width 线宽，像素
     */
    @JvmStatic
    fun glLineWidth(width: Float) = backend.glLineWidth(width)

    /**
     * 委托当前后端执行 [RenderBackend.glPixelStorei]，参数、返回值与线程约束同该方法。
     *
     * @param pname 像素存储参数枚举
     * @param param 该参数的整数值
     */
    @JvmStatic
    fun glPixelStorei(pname: Int, param: Int) = backend.glPixelStorei(pname, param)

    /**
     * 委托当前后端执行 [RenderBackend.glScissor]，参数、返回值与线程约束同该方法。
     *
     * @param x 矩形左下角横坐标，窗口像素
     * @param y 矩形左下角纵坐标，窗口像素
     * @param width 矩形宽度，像素
     * @param height 矩形高度，像素
     */
    @JvmStatic
    fun glScissor(x: Int, y: Int, width: Int, height: Int) = backend.glScissor(x, y, width, height)

    /**
     * 委托当前后端执行 [RenderBackend.glTexParameterf]，参数、返回值与线程约束同该方法。
     *
     * @param target 纹理目标
     * @param pname 纹理参数枚举
     * @param param 参数值
     */
    @JvmStatic
    fun glTexParameterf(target: Int, pname: Int, param: Float) = backend.glTexParameterf(target, pname, param)

    /**
     * 委托当前后端执行 [RenderBackend.glTexParameteri]，参数、返回值与线程约束同该方法。
     *
     * @param target 纹理目标
     * @param pname 纹理参数枚举
     * @param param 参数值
     */
    @JvmStatic
    fun glTexParameteri(target: Int, pname: Int, param: Int) = backend.glTexParameteri(target, pname, param)

    /**
     * 委托当前后端执行 [RenderBackend.glViewport]，参数、返回值与线程约束同该方法。
     *
     * @param x 区域左下角横坐标，像素
     * @param y 区域左下角纵坐标，像素
     * @param width 区域宽度，像素
     * @param height 区域高度，像素
     */
    @JvmStatic
    fun glViewport(x: Int, y: Int, width: Int, height: Int) = backend.glViewport(x, y, width, height)

    /**
     * 委托当前后端执行 [RenderBackend.glActiveTexture]，参数、返回值与线程约束同该方法。
     *
     * @param texture GL_TEXTURE0 加单元索引的枚举值
     */
    @JvmStatic
    fun glActiveTexture(texture: Int) = backend.glActiveTexture(texture)

    /**
     * 委托当前后端执行 [RenderBackend.glBlendColor]，参数、返回值与线程约束同该方法。
     *
     * @param red 红通道
     * @param green 绿通道
     * @param blue 蓝通道
     * @param alpha 透明度
     */
    @JvmStatic
    fun glBlendColor(red: Float, green: Float, blue: Float, alpha: Float) = backend.glBlendColor(red, green, blue, alpha)

    /**
     * 委托当前后端执行 [RenderBackend.glBlendFuncSeparate]，参数、返回值与线程约束同该方法。
     *
     * @param srcRGB 源 RGB 因子
     * @param dstRGB 目标 RGB 因子
     * @param srcAlpha 源 Alpha 因子
     * @param dstAlpha 目标 Alpha 因子
     */
    @JvmStatic
    fun glBlendFuncSeparate(srcRGB: Int, dstRGB: Int, srcAlpha: Int, dstAlpha: Int) = backend.glBlendFuncSeparate(srcRGB, dstRGB, srcAlpha, dstAlpha)

    /**
     * 委托当前后端执行 [RenderBackend.glBindBuffer]，参数、返回值与线程约束同该方法。
     *
     * @param target 缓冲绑定目标
     * @param buffer 缓冲句柄，0 表示解除绑定
     */
    @JvmStatic
    fun glBindBuffer(target: Int, buffer: Int) = backend.glBindBuffer(target, buffer)

    /**
     * 委托当前后端执行 [RenderBackend.glAttachShader]，参数、返回值与线程约束同该方法。
     *
     * @param program 程序句柄
     * @param shader 着色器句柄
     */
    @JvmStatic
    fun glAttachShader(program: Int, shader: Int) = backend.glAttachShader(program, shader)

    /**
     * 委托当前后端执行 [RenderBackend.glCompileShader]，参数、返回值与线程约束同该方法。
     *
     * @param shader 着色器句柄
     */
    @JvmStatic
    fun glCompileShader(shader: Int) = backend.glCompileShader(shader)

    /**
     * 委托当前后端执行 [RenderBackend.glCreateProgram]，参数、返回值与线程约束同该方法。
     *
     * @return 程序句柄，使用结束后由调用方交给 glDeleteProgram
     */
    @JvmStatic
    fun glCreateProgram(): Int = backend.glCreateProgram()

    /**
     * 委托当前后端执行 [RenderBackend.glCreateShader]，参数、返回值与线程约束同该方法。
     *
     * @param type 顶点或片元着色器等类型枚举
     * @return 着色器句柄，使用结束后由调用方交给 glDeleteShader
     */
    @JvmStatic
    fun glCreateShader(type: Int): Int = backend.glCreateShader(type)

    /**
     * 委托当前后端执行 [RenderBackend.glDeleteProgram]，参数、返回值与线程约束同该方法。
     *
     * @param program 待释放的程序句柄
     */
    @JvmStatic
    fun glDeleteProgram(program: Int) = backend.glDeleteProgram(program)

    /**
     * 委托当前后端执行 [RenderBackend.glDeleteShader]，参数、返回值与线程约束同该方法。
     *
     * @param shader 待释放的着色器句柄
     */
    @JvmStatic
    fun glDeleteShader(shader: Int) = backend.glDeleteShader(shader)

    /**
     * 委托当前后端执行 [RenderBackend.glDisableVertexAttribArray]，参数、返回值与线程约束同该方法。
     *
     * @param index 顶点属性索引
     */
    @JvmStatic
    fun glDisableVertexAttribArray(index: Int) = backend.glDisableVertexAttribArray(index)

    /**
     * 委托当前后端执行 [RenderBackend.glEnableVertexAttribArray]，参数、返回值与线程约束同该方法。
     *
     * @param index 顶点属性索引
     */
    @JvmStatic
    fun glEnableVertexAttribArray(index: Int) = backend.glEnableVertexAttribArray(index)

    /**
     * 委托当前后端执行 [RenderBackend.glLinkProgram]，参数、返回值与线程约束同该方法。
     *
     * @param program 程序句柄
     */
    @JvmStatic
    fun glLinkProgram(program: Int) = backend.glLinkProgram(program)

    /**
     * 委托当前后端执行 [RenderBackend.glUniform1f]，参数、返回值与线程约束同该方法。
     *
     * @param location uniform 位置，-1 按 GL 约定忽略
     * @param x 分量值
     */
    @JvmStatic
    fun glUniform1f(location: Int, x: Float) = backend.glUniform1f(location, x)

    /**
     * 委托当前后端执行 [RenderBackend.glUniform1i]，参数、返回值与线程约束同该方法。
     *
     * @param location uniform 位置，-1 按 GL 约定忽略
     * @param x 分量值
     */
    @JvmStatic
    fun glUniform1i(location: Int, x: Int) = backend.glUniform1i(location, x)

    /**
     * 委托当前后端执行 [RenderBackend.glUniform2f]，参数、返回值与线程约束同该方法。
     *
     * @param location uniform 位置，-1 按 GL 约定忽略
     * @param x 第一分量
     * @param y 第二分量
     */
    @JvmStatic
    fun glUniform2f(location: Int, x: Float, y: Float) = backend.glUniform2f(location, x, y)

    /**
     * 委托当前后端执行 [RenderBackend.glUniform4f]，参数、返回值与线程约束同该方法。
     *
     * @param location uniform 位置，-1 按 GL 约定忽略
     * @param x 第一分量
     * @param y 第二分量
     * @param z 第三分量
     * @param w 第四分量
     */
    @JvmStatic
    fun glUniform4f(location: Int, x: Float, y: Float, z: Float, w: Float) = backend.glUniform4f(location, x, y, z, w)

    /**
     * 委托当前后端执行 [RenderBackend.glUseProgram]，参数、返回值与线程约束同该方法。
     *
     * @param program 已链接程序句柄，0 表示取消当前程序
     */
    @JvmStatic
    fun glUseProgram(program: Int) = backend.glUseProgram(program)

    /**
     * 委托当前后端执行 [RenderBackend.glBindFramebuffer]，参数、返回值与线程约束同该方法。
     *
     * @param target 帧缓冲绑定目标
     * @param framebuffer 帧缓冲句柄，0 表示默认帧缓冲
     */
    @JvmStatic
    fun glBindFramebuffer(target: Int, framebuffer: Int) = backend.glBindFramebuffer(target, framebuffer)

    /**
     * 委托当前后端执行 [RenderBackend.glCheckFramebufferStatus]，参数、返回值与线程约束同该方法。
     *
     * @param target 帧缓冲目标
     * @return 完整状态或具体不完整原因的 GL 枚举
     */
    @JvmStatic
    fun glCheckFramebufferStatus(target: Int): Int = backend.glCheckFramebufferStatus(target)

    /**
     * 委托当前后端执行 [RenderBackend.glFramebufferTexture2D]，参数、返回值与线程约束同该方法。
     *
     * @param target 帧缓冲目标
     * @param attachment 附加点枚举
     * @param textarget 纹理目标或立方体面
     * @param texture 纹理句柄，0 表示解除附加
     * @param level mip 层级
     */
    @JvmStatic
    fun glFramebufferTexture2D(target: Int, attachment: Int, textarget: Int, texture: Int, level: Int) = backend.glFramebufferTexture2D(target, attachment, textarget, texture, level)
}
