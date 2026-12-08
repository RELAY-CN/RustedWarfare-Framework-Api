package kim.der.relaycn.rwframework

/** 回调运行在游戏当前的 GL 上下文线程上。参数和返回值沿用原版 GL 调用约定。 */
interface RenderBackend {
    /**
     * 绑定纹理到当前纹理单元。
     *
     * @param target 纹理绑定目标枚举
     * @param texture 纹理句柄，0 表示解除绑定
     */
    fun glBindTexture(target: Int, texture: Int)
    /**
     * 设置源与目标颜色的混合因子。
     *
     * @param sfactor 源颜色混合因子
     * @param dfactor 目标颜色混合因子
     */
    fun glBlendFunc(sfactor: Int, dfactor: Int)
    /**
     * 用当前清除值清理指定缓冲区。
     *
     * @param mask 颜色、深度或模板缓冲位的组合
     */
    fun glClear(mask: Int)
    /**
     * 设置后续颜色缓冲清除使用的颜色。
     *
     * @param red 红通道
     * @param green 绿通道
     * @param blue 蓝通道
     * @param alpha 透明度
     */
    fun glClearColor(red: Float, green: Float, blue: Float, alpha: Float)
    /**
     * 设置颜色缓冲各分量的写入开关。
     *
     * @param red 是否写红通道
     * @param green 是否写绿通道
     * @param blue 是否写蓝通道
     * @param alpha 是否写透明度
     */
    fun glColorMask(red: Boolean, green: Boolean, blue: Boolean, alpha: Boolean)
    /**
     * 设置深度缓冲写入开关。
     *
     * @param enabled 是否允许更新深度缓冲
     */
    fun glDepthMask(enabled: Boolean)
    /**
     * 设置片元深度比较函数。
     *
     * @param func 深度比较枚举
     */
    fun glDepthFunc(func: Int)
    /**
     * 禁用当前上下文的一项能力。
     *
     * @param cap 能力枚举
     */
    fun glDisable(cap: Int)
    /**
     * 使用当前顶点属性绑定提交非索引绘制。
     *
     * @param mode 图元类型
     * @param first 首个顶点索引
     * @param count 读取的顶点数量
     */
    fun glDrawArrays(mode: Int, first: Int, count: Int)
    /**
     * 启用当前上下文的一项能力。
     *
     * @param cap 能力枚举
     */
    fun glEnable(cap: Int)
    /**
     * 等待此前提交的 GL 操作完成。
     */
    fun glFinish()
    /**
     * 提交待处理的 GL 命令，不保证执行完成。
     */
    fun glFlush()
    /**
     * 读取当前上下文的一个错误标记。
     *
     * @return GL 错误枚举，无错误时为 GL_NO_ERROR
     */
    fun glGetError(): Int
    /**
     * 设置实现相关的处理提示。
     *
     * @param target 提示目标枚举
     * @param mode 提示模式枚举
     */
    fun glHint(target: Int, mode: Int)
    /**
     * 设置线段光栅化宽度，实际范围由后端能力决定。
     *
     * @param width 线宽，像素
     */
    fun glLineWidth(width: Float)
    /**
     * 设置像素上传或读取时的存储布局。
     *
     * @param pname 像素存储参数枚举
     * @param param 该参数的整数值
     */
    fun glPixelStorei(pname: Int, param: Int)
    /**
     * 设置裁剪矩形；是否启用裁剪由 GL_SCISSOR_TEST 决定。
     *
     * @param x 矩形左下角横坐标，窗口像素
     * @param y 矩形左下角纵坐标，窗口像素
     * @param width 矩形宽度，像素
     * @param height 矩形高度，像素
     */
    fun glScissor(x: Int, y: Int, width: Int, height: Int)
    /**
     * 设置当前绑定纹理的浮点参数。
     *
     * @param target 纹理目标
     * @param pname 纹理参数枚举
     * @param param 参数值
     */
    fun glTexParameterf(target: Int, pname: Int, param: Float)
    /**
     * 设置当前绑定纹理的整数或枚举参数。
     *
     * @param target 纹理目标
     * @param pname 纹理参数枚举
     * @param param 参数值
     */
    fun glTexParameteri(target: Int, pname: Int, param: Int)
    /**
     * 设置归一化设备坐标映射到窗口的区域。
     *
     * @param x 区域左下角横坐标，像素
     * @param y 区域左下角纵坐标，像素
     * @param width 区域宽度，像素
     * @param height 区域高度，像素
     */
    fun glViewport(x: Int, y: Int, width: Int, height: Int)
    /**
     * 选择后续纹理状态操作作用的纹理单元。
     *
     * @param texture GL_TEXTURE0 加单元索引的枚举值
     */
    fun glActiveTexture(texture: Int)
    /**
     * 设置混合公式引用的常量颜色。
     *
     * @param red 红通道
     * @param green 绿通道
     * @param blue 蓝通道
     * @param alpha 透明度
     */
    fun glBlendColor(red: Float, green: Float, blue: Float, alpha: Float)
    /**
     * 分别设置 RGB 与 Alpha 的混合因子。
     *
     * @param srcRGB 源 RGB 因子
     * @param dstRGB 目标 RGB 因子
     * @param srcAlpha 源 Alpha 因子
     * @param dstAlpha 目标 Alpha 因子
     */
    fun glBlendFuncSeparate(srcRGB: Int, dstRGB: Int, srcAlpha: Int, dstAlpha: Int)
    /**
     * 绑定缓冲区到指定目标。
     *
     * @param target 缓冲绑定目标
     * @param buffer 缓冲句柄，0 表示解除绑定
     */
    fun glBindBuffer(target: Int, buffer: Int)
    /**
     * 把已创建的着色器附加到程序，链接仍需显式执行。
     *
     * @param program 程序句柄
     * @param shader 着色器句柄
     */
    fun glAttachShader(program: Int, shader: Int)
    /**
     * 编译着色器源码；编译结果须通过后端状态查询确认。
     *
     * @param shader 着色器句柄
     */
    fun glCompileShader(shader: Int)
    /**
     * 创建尚未链接的程序对象。
     *
     * @return 程序句柄，使用结束后由调用方交给 glDeleteProgram
     */
    fun glCreateProgram(): Int
    /**
     * 创建指定类型的着色器对象。
     *
     * @param type 顶点或片元着色器等类型枚举
     * @return 着色器句柄，使用结束后由调用方交给 glDeleteShader
     */
    fun glCreateShader(type: Int): Int
    /**
     * 删除程序对象或标记为待释放，实际释放遵循 GL 引用规则。
     *
     * @param program 待释放的程序句柄
     */
    fun glDeleteProgram(program: Int)
    /**
     * 删除着色器或标记为待释放，已附加对象的释放遵循 GL 引用规则。
     *
     * @param shader 待释放的着色器句柄
     */
    fun glDeleteShader(shader: Int)
    /**
     * 停用指定索引的顶点属性数组。
     *
     * @param index 顶点属性索引
     */
    fun glDisableVertexAttribArray(index: Int)
    /**
     * 启用指定索引的顶点属性数组。
     *
     * @param index 顶点属性索引
     */
    fun glEnableVertexAttribArray(index: Int)
    /**
     * 链接程序中已附加的着色器；链接结果须另行查询。
     *
     * @param program 程序句柄
     */
    fun glLinkProgram(program: Int)
    /**
     * 设置当前程序的单分量浮点 uniform。
     *
     * @param location uniform 位置，-1 按 GL 约定忽略
     * @param x 分量值
     */
    fun glUniform1f(location: Int, x: Float)
    /**
     * 设置当前程序的单分量整数 uniform 或采样器索引。
     *
     * @param location uniform 位置，-1 按 GL 约定忽略
     * @param x 分量值
     */
    fun glUniform1i(location: Int, x: Int)
    /**
     * 设置当前程序的双分量浮点 uniform。
     *
     * @param location uniform 位置，-1 按 GL 约定忽略
     * @param x 第一分量
     * @param y 第二分量
     */
    fun glUniform2f(location: Int, x: Float, y: Float)
    /**
     * 设置当前程序的四分量浮点 uniform。
     *
     * @param location uniform 位置，-1 按 GL 约定忽略
     * @param x 第一分量
     * @param y 第二分量
     * @param z 第三分量
     * @param w 第四分量
     */
    fun glUniform4f(location: Int, x: Float, y: Float, z: Float, w: Float)
    /**
     * 选择后续绘制使用的程序。
     *
     * @param program 已链接程序句柄，0 表示取消当前程序
     */
    fun glUseProgram(program: Int)
    /**
     * 绑定后续帧缓冲操作的目标。
     *
     * @param target 帧缓冲绑定目标
     * @param framebuffer 帧缓冲句柄，0 表示默认帧缓冲
     */
    fun glBindFramebuffer(target: Int, framebuffer: Int)
    /**
     * 检查当前绑定帧缓冲的完整性。
     *
     * @param target 帧缓冲目标
     * @return 完整状态或具体不完整原因的 GL 枚举
     */
    fun glCheckFramebufferStatus(target: Int): Int
    /**
     * 把纹理的指定 mip 层附加到当前帧缓冲。
     *
     * @param target 帧缓冲目标
     * @param attachment 附加点枚举
     * @param textarget 纹理目标或立方体面
     * @param texture 纹理句柄，0 表示解除附加
     * @param level mip 层级
     */
    fun glFramebufferTexture2D(target: Int, attachment: Int, textarget: Int, texture: Int, level: Int)
}
