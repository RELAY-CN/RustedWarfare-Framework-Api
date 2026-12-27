package kim.der.relaycn.rwframework.capture

/**
 * 宿主合成帧的一次读回。物理像素用于编码，逻辑尺寸用于把坐标映射回宿主的输入空间。
 *
 * @property width 物理像素宽度
 * @property height 物理像素高度
 * @property logicalWidth 宿主输入坐标空间的宽度
 * @property logicalHeight 宿主输入坐标空间的高度
 * @property rgba 请求方持有的 RGBA8888 字节，从顶行开始从左至右紧密排列
 * @throws IllegalArgumentException 任一尺寸非正，或字节数与物理像素尺寸不匹配
 */
class CapturedFrame(
    val width: Int,
    val height: Int,
    val logicalWidth: Int,
    val logicalHeight: Int,
    val rgba: ByteArray,
) {
    init {
        require(width > 0 && height > 0 && logicalWidth > 0 && logicalHeight > 0)
        require(rgba.size % 4 == 0 && rgba.size / 4L == width.toLong() * height) {
            "RGBA byte count does not match frame size: ${width}x$height"
        }
    }
}
