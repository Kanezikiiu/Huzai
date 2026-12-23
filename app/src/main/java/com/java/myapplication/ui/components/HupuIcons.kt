package com.java.myapplication.ui.components

import androidx.compose.material.icons.materialIcon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes

/**
 * 1.223：按 Lucide 风格内嵌「描边图标」——细线 + 圆头圆角（与填充式图标区分，
 * 用于信息流 meta 行等小号点缀场景）。
 */
private fun ImageVector.Builder.strokePath(d: String, width: Float = 2f): ImageVector.Builder =
    addPath(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathData = addPathNodes(d),
    )
/** 播放器控制条图标 path（运行时 addPathNodes 解析，见 HupuIconPathTest 冒烟） */
private const val REPLAY_PATH =
    "M12,5V1L7,6l5,5V7c3.31,0,6,2.69,6,6s-2.69,6,-6,6-6,-2.69,-6,-6H4c0,4.42,3.58,8,8,8s8,-3.58,8,-8-3.58,-8,-8,-8z"

/** `REPLAY_PATH` 绕 x=12 镜像（x′ = 24 − x / dx′ = −dx），供「快进」使用。 */
private const val FORWARD_PATH =
    "M12,5V1L17,6l-5,5V7c-3.31,0,-6,2.69,-6,6s2.69,6,6,6,6,-2.69,6,-6H20c0,4.42,-3.58,8,-8,8s-8,-3.58,-8,-8,3.58,-8,8,-8z"
private const val FULLSCREEN_PATH =
    "M7,14H5v5h5v-2H7V14zM5,10h2V7h3V5H5V10zM17,17h-3v2h5v-5h-2V17zM14,5v2h3v3h2V5H14z"
private const val FULLSCREEN_EXIT_PATH =
    "M5,16h3v3h2v-5H5V16zM8,8H5v2h5V5H8V8zM14,19h2v-3h3v-2h-5V19zM16,8V5h-2v5h5V8H16z"
private const val PICTURE_IN_PICTURE_PATH =
    "M19,11h-8v6h8v-6zM23,19V4.98C23,3.88 22.1,3 21,3H3c-1.1,0 -2,0.88 -2,1.98V19c0,1.1 0.9,2 2,2h18c1.1,0 2,-0.9 2,-2zM21,19.02H3V4.97h18v14.05z"
// 1.377 加载失败页：Material cloud_off 24px（云断开 = 网络不可用）
private const val CLOUD_OFF_PATH =
    "M19.35,10.04C18.67,6.59 15.64,4 12,4c-1.48,0 -2.85,0.43 -4.01,1.17l1.46,1.46C10.21,6.23 11.08,6 12,6c3.04,0 5.5,2.46 5.5,5.5v0.5H19c1.66,0 3,1.34 3,3 0,1.13 -0.64,2.11 -1.56,2.62l1.45,1.45C23.16,18.16 24,16.68 24,15c0,-2.64 -2.05,-4.78 -4.65,-4.96zM3,5.27l2.75,2.74C2.56,8.15 0,10.77 0,14c0,3.31 2.69,6 6,6h11.73l2,2L21,20.73 4.27,4 3,5.27zM7.73,10l8,8H6c-2.21,0 -4,-1.79 -4,-4s1.79,-4 4,-4h1.73z"
private const val LOCK_PATH =
    "M18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10C20,8.9 19.1,8 18,8zM12,17c-1.1,0 -2,-0.9 -2,-2s0.9,-2 2,-2s2,0.9 2,2S13.1,17 12,17zM15.1,8H8.9V6c0,-1.71 1.39,-3.1 3.1,-3.1s3.1,1.39 3.1,3.1V8z"
private const val LOCK_OPEN_PATH =
    "M12,17c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2 -2,0.9 -2,2 0.9,2 2,2zM18,8h-1V6c0,-2.76 -2.24,-5 -5,-5S7,3.24 7,6h1.9c0,-1.71 1.39,-3.1 3.1,-3.1s3.1,1.39 3.1,3.1v2H6c-1.1,0 -2,0.9 -2,2v10c0,1.1 0.9,2 2,2h12c1.1,0 2,-0.9 2,-2V10c0,-1.1 -0.9,-2 -2,-2z"

/**
 * 按需 Material 圆角图标：直接嵌入 Google 官方 24px SVG path 数据（addPathNodes 解析）。
 * 不引入 material-icons-extended 全量包（debug 不做 shrink，全量包会把 dex 拖大十几 MB），
 * 每个图标仅 ~0.5KB path 字符串，真正按需。
 */
object HupuIcons {
    /** 1.223 信息流 meta「点亮」：闪光（Lucide sparkles，ISC 许可） */
    val MetaLight: ImageVector = materialIcon(name = "HupuIcons.MetaLight") {
        strokePath("M11.017 2.814a1 1 0 0 1 1.966 0l1.051 5.558a2 2 0 0 0 1.594 1.594l5.558 1.051a1 1 0 0 1 0 1.966l-5.558 1.051a2 2 0 0 0-1.594 1.594l-1.051 5.558a1 1 0 0 1-1.966 0l-1.051-5.558a2 2 0 0 0-1.594-1.594l-5.558-1.051a1 1 0 0 1 0-1.966l5.558-1.051a2 2 0 0 0 1.594-1.594z")
        strokePath("M20 2v4")
        strokePath("M22 4h-4")
    }

    /** 1.223 信息流 meta「评论」：圆气泡（Lucide message-circle，ISC 许可） */
    val MetaComment: ImageVector = materialIcon(name = "HupuIcons.MetaComment") {
        strokePath("M2.992 16.342a2 2 0 0 1 .094 1.167l-1.065 3.29a1 1 0 0 0 1.236 1.168l3.413-.998a2 2 0 0 1 1.099.092 10 10 0 1 0-4.777-4.719")
    }

    /** 1.223：信息流「点亮」**金色实心**版——主星填充 + 两支小星光仍描边（真机反馈：试试金色填充） */
    val MetaLightFilled: ImageVector = materialIcon(name = "HupuIcons.MetaLightFilled") {
        addPath(
            fill = SolidColor(Color.Black),
            pathData = addPathNodes("M11.017 2.814a1 1 0 0 1 1.966 0l1.051 5.558a2 2 0 0 0 1.594 1.594l5.558 1.051a1 1 0 0 1 0 1.966l-5.558 1.051a2 2 0 0 0-1.594 1.594l-1.051 5.558a1 1 0 0 1-1.966 0l-1.051-5.558a2 2 0 0 0-1.594-1.594l-5.558-1.051a1 1 0 0 1 0-1.966l5.558-1.051a2 2 0 0 0 1.594-1.594z"),
        )
        strokePath("M20 2v4")
        strokePath("M22 4h-4")
    }

    val History: ImageVector = materialIcon(name = "HupuIcons.History") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M13.26 3C8.17 2.86 4 6.95 4 12H2.21c-.45 0-.67.54-.35.85l2.79 2.8c.2.2.51.2.71 0l2.79-2.8c.31-.31.09-.85-.36-.85H6c0-3.9 3.18-7.05 7.1-7 3.72.05 6.85 3.18 6.9 6.9.05 3.91-3.1 7.1-7 7.1-1.61 0-3.1-.55-4.28-1.48-.4-.31-.96-.28-1.32.08-.42.42-.39 1.13.08 1.49C9 20.29 10.91 21 13 21c5.05 0 9.14-4.17 9-9.26-.13-4.69-4.05-8.61-8.74-8.74zm-.51 5c-.41 0-.75.34-.75.75v3.68c0 .35.19.68.49.86l3.12 1.85c.36.21.82.09 1.03-.26.21-.36.09-.82-.26-1.03l-2.88-1.71v-3.4c0-.4-.34-.74-.75-.74z"))
    }
    val Tune: ImageVector = materialIcon(name = "HupuIcons.Tune") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M3 18c0 .55.45 1 1 1h5v-2H4c-.55 0-1 .45-1 1zM3 6c0 .55.45 1 1 1h9V5H4c-.55 0-1 .45-1 1zm10 14v-1h7c.55 0 1-.45 1-1s-.45-1-1-1h-7v-1c0-.55-.45-1-1-1s-1 .45-1 1v4c0 .55.45 1 1 1s1-.45 1-1zM7 10v1H4c-.55 0-1 .45-1 1s.45 1 1 1h3v1c0 .55.45 1 1 1s1-.45 1-1v-4c0-.55-.45-1-1-1s-1 .45-1 1zm14 2c0-.55-.45-1-1-1h-9v2h9c.55 0 1-.45 1-1zm-5-3c.55 0 1-.45 1-1V7h3c.55 0 1-.45 1-1s-.45-1-1-1h-3V4c0-.55-.45-1-1-1s-1 .45-1 1v4c0 .55.45 1 1 1z"))
    }
    val FilterAlt: ImageVector = materialIcon(name = "HupuIcons.FilterAlt") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M4.25,5.61C6.57,8.59,10,13,10,13v5c0,1.1,0.9,2,2,2h0c1.1,0,2-0.9,2-2v-5c0,0,3.43-4.41,5.75-7.39 C20.26,4.95,19.79,4,18.95,4H5.04C4.21,4,3.74,4.95,4.25,5.61z"))
    }

    /**
     * 1.258：**数据排行**图标（三根竖柱，圆头线条）——用于「NBA 数据」入口。
     * 与筛选图标同一套描边语言，24dp 下清晰。
     */
    val BarChart: ImageVector = materialIcon(name = "HupuIcons.BarChart") {
        strokePath("M6,19V12", width = 3.2f)
        strokePath("M12,19V7", width = 3.2f)
        strokePath("M18,19V15", width = 3.2f)
    }
    /**
     * 1.291：**排行榜**图标 —— 三行「圆点 + 横条」，用于「足球数据」入口。
     *
     * 刻意与 [BarChart]（三根竖柱）区分：这里是「列表/榜单」语义，
     * 圆点 + 横条在 24dp 下更像一张榜单，不会和柱状图混淆。
     */
    val RankingList: ImageVector = materialIcon(name = "HupuIcons.RankingList") {
        // 三行横条（长度递减，暗示排名）
        strokePath("M9,7H20", width = 1.8f)
        strokePath("M9,12H17.5", width = 1.8f)
        strokePath("M9,17H15", width = 1.8f)
        // 行首圆点
        addPath(
            fill = SolidColor(Color.Black),
            pathData = addPathNodes("M5.2,7m-1.7,0a1.7,1.7 0,1 1,3.4 0a1.7,1.7 0,1 1,-3.4 0"),
        )
        addPath(
            fill = SolidColor(Color.Black),
            pathData = addPathNodes("M5.2,12m-1.7,0a1.7,1.7 0,1 1,3.4 0a1.7,1.7 0,1 1,-3.4 0"),
        )
        addPath(
            fill = SolidColor(Color.Black),
            pathData = addPathNodes("M5.2,17m-1.7,0a1.7,1.7 0,1 1,3.4 0a1.7,1.7 0,1 1,-3.4 0"),
        )
    }

    /**
     * 1.245：**筛选（滑杆）** —— 两条水平滑轨 + 各一个实心圆点。
     *
     * 替换原先的实心漏斗（`FilterAlt`）：24dp 小尺寸下漏斗的填充块太重、轮廓发闷，
     * 而「滑杆」是当下更通行的筛选语义，细线 + 圆点在玻璃圆钮里也更轻盈。
     *
     * 画法要点：圆点处的轨道**断开**（两段线 + 实心圆），否则线从圆里穿过去会显脏；
     * 线段端点用圆头（`strokePath` 默认 `StrokeCap.Round`），与全站描边图标同一语言。
     */
    val FilterSliders: ImageVector = materialIcon(name = "HupuIcons.FilterSliders") {
        // 上轨：以 x=10 为圆点，左右两段留出缺口
        strokePath("M4,9H7.2", width = 1.8f)
        strokePath("M12.8,9H20", width = 1.8f)
        // 下轨：以 x=14 为圆点
        strokePath("M4,15H11.2", width = 1.8f)
        strokePath("M16.8,15H20", width = 1.8f)
        // 两个实心圆点
        addPath(
            fill = SolidColor(Color.Black),
            pathData = addPathNodes("M10,9m-2.6,0a2.6,2.6 0,1 1,5.2 0a2.6,2.6 0,1 1,-5.2 0"),
        )
        addPath(
            fill = SolidColor(Color.Black),
            pathData = addPathNodes("M14,15m-2.6,0a2.6,2.6 0,1 1,5.2 0a2.6,2.6 0,1 1,-5.2 0"),
        )
    }
    val FormatSize: ImageVector = materialIcon(name = "HupuIcons.FormatSize") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M9 5.5c0 .83.67 1.5 1.5 1.5H14v10.5c0 .83.67 1.5 1.5 1.5s1.5-.67 1.5-1.5V7h3.5c.83 0 1.5-.67 1.5-1.5S21.33 4 20.5 4h-10C9.67 4 9 4.67 9 5.5zM4.5 12H6v5.5c0 .83.67 1.5 1.5 1.5S9 18.33 9 17.5V12h1.5c.83 0 1.5-.67 1.5-1.5S11.33 9 10.5 9h-6C3.67 9 3 9.67 3 10.5S3.67 12 4.5 12z"))
    }
    /** 1.224d：球员 PK 的「换人」图标（Material swap_horiz 24px path） */
    val SwapHoriz: ImageVector = materialIcon(name = "HupuIcons.SwapHoriz") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M6.99 11L3 15l3.99 4v-3H14v-2H6.99v-3zM21 9l-3.99-4v3H10v2h7.01v3L21 9z"))
    }
    /** 1.224n：「导出 / 保存到文件」图标（Material file_download 24px path，自绘） */
    val Download: ImageVector = materialIcon(name = "HupuIcons.Download") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z"))
    }

    /** 1.224o：「加」图标（Material add 24px path，自绘；供投票选项步进器用） */
    val Add: ImageVector = materialIcon(name = "HupuIcons.Add") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"))
    }

    /** 1.224o：「减」图标（Material remove 24px path，自绘；供投票选项步进器用） */
    val Remove: ImageVector = materialIcon(name = "HupuIcons.Remove") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19 13H5v-2h14v2z"))
    }

    val Logout: ImageVector = materialIcon(name = "HupuIcons.Logout") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M5,5h6c0.55,0,1-0.45,1-1v0c0-0.55-0.45-1-1-1H5C3.9,3,3,3.9,3,5v14c0,1.1,0.9,2,2,2h6c0.55,0,1-0.45,1-1v0 c0-0.55-0.45-1-1-1H5V5z"))
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M20.65,11.65l-2.79-2.79C17.54,8.54,17,8.76,17,9.21V11h-7c-0.55,0-1,0.45-1,1v0c0,0.55,0.45,1,1,1h7v1.79 c0,0.45,0.54,0.67,0.85,0.35l2.79-2.79C20.84,12.16,20.84,11.84,20.65,11.65z"))
    }
    val Speed: ImageVector = materialIcon(name = "HupuIcons.Speed") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19.46 10a1 1 0 0 0-.07 1 7.55 7.55 0 0 1 .52 1.81 8 8 0 0 1-.69 4.73 1 1 0 0 1-.89.53H5.68a1 1 0 0 1-.89-.54A8 8 0 0 1 13 6.06a7.69 7.69 0 0 1 2.11.56 1 1 0 0 0 1-.07 1 1 0 0 0-.17-1.76A10 10 0 0 0 3.35 19a2 2 0 0 0 1.72 1h13.85a2 2 0 0 0 1.74-1 10 10 0 0 0 .55-8.89 1 1 0 0 0-1.75-.11z"))
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M10.59 12.59a2 2 0 0 0 2.83 2.83l5.66-8.49z"))
    }
    val ManageSearch: ImageVector = materialIcon(name = "HupuIcons.ManageSearch") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M6,9H3C2.45,9,2,8.55,2,8v0c0-0.55,0.45-1,1-1h3c0.55,0,1,0.45,1,1v0C7,8.55,6.55,9,6,9z M6,12H3c-0.55,0-1,0.45-1,1v0 c0,0.55,0.45,1,1,1h3c0.55,0,1-0.45,1-1v0C7,12.45,6.55,12,6,12z M19.88,18.29l-3.12-3.12c-0.86,0.56-1.89,0.88-3,0.82 c-2.37-0.11-4.4-1.96-4.72-4.31C8.6,8.33,11.49,5.5,14.87,6.07c1.95,0.33,3.57,1.85,4,3.78c0.33,1.46,0.01,2.82-0.7,3.9l3.13,3.13 c0.39,0.39,0.39,1.02,0,1.41l0,0C20.91,18.68,20.27,18.68,19.88,18.29z M17,11c0-1.65-1.35-3-3-3s-3,1.35-3,3s1.35,3,3,3 S17,12.65,17,11z M3,19h8c0.55,0,1-0.45,1-1v0c0-0.55-0.45-1-1-1H3c-0.55,0-1,0.45-1,1v0C2,18.55,2.45,19,3,19z"))
    }
    val CopyAll: ImageVector = materialIcon(name = "HupuIcons.CopyAll") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M18,2H9C7.9,2,7,2.9,7,4v12c0,1.1,0.9,2,2,2h9c1.1,0,2-0.9,2-2V4C20,2.9,19.1,2,18,2z M18,16H9V4h9V16z M3,15v-2h2v2H3z M3,9.5h2v2H3V9.5z M10,20h2v2h-2V20z M3,18.5v-2h2v2H3z M5,22c-1.1,0-2-0.9-2-2h2V22z M8.5,22h-2v-2h2V22z M13.5,22L13.5,22l0-2h2 v0C15.5,21.1,14.6,22,13.5,22z M5,6L5,6l0,2H3v0C3,6.9,3.9,6,5,6z"))
    }
    val StarRate: ImageVector = materialIcon(name = "HupuIcons.StarRate") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M14.43,10l-1.47-4.84c-0.29-0.95-1.63-0.95-1.91,0L9.57,10H5.12c-0.97,0-1.37,1.25-0.58,1.81l3.64,2.6l-1.43,4.61 c-0.29,0.93,0.79,1.68,1.56,1.09L12,17.31l3.69,2.81c0.77,0.59,1.85-0.16,1.56-1.09l-1.43-4.61l3.64-2.6 c0.79-0.57,0.39-1.81-0.58-1.81H14.43z"))
    }
    /** 表情按钮（Material mood 24px） */
    val EmojiMood: ImageVector = materialIcon(name = "HupuIcons.EmojiMood") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M11.99,2C6.47,2 2,6.48 2,12s4.47,10 9.99,10C17.52,22 22,17.52 22,12S17.52,2 11.99,2zM12,20c-4.42,0 -8,-3.58 -8,-8s3.58,-8 8,-8 8,3.58 8,8 -3.58,8 -8,8zM15.5,9c0.83,0 1.5,-0.67 1.5,-1.5S16.33,6 15.5,6 14,6.67 14,7.5 14.67,9 15.5,9zM8.5,9C9.33,9 10,8.33 10,7.5S9.33,6 8.5,6 7,6.67 7,7.5 7.67,9 8.5,9zM12,17.5c2.33,0 4.31,-1.46 5.11,-3.5H6.89c0.8,2.04 2.78,3.5 5.11,3.5z"))
    }
    /** 图片按钮（Material image 24px） */
    val ImageIcon: ImageVector = materialIcon(name = "HupuIcons.ImageIcon") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M21,19V5c0,-1.1 -0.9,-2 -2,-2H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2zM8.5,13.5l2.5,3.01L14.5,12l4.5,6H5l3.5,-4.5z"))
    }
    /** 1.198 发送箭头（Material arrow_upward 24px，自绘；私信输入条的圆形发送按钮用） */
    val SendArrow: ImageVector = materialIcon(name = "HupuIcons.SendArrow") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M4,12l1.41,1.41L11,7.83V20h2V7.83l5.58,5.59L20,12l-8,-8 -8,8z"))
    }
    /** 分享箭头：弧线向右拐（Material reply 水平镜像，无方框，官方 24px path 变换） */
    val IosShare: ImageVector = materialIcon(name = "HupuIcons.IosShare") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M14,9L14,5l7,7l-7,7v-4.1c-5,0,-8.5,1.6,-11,5.1C4,15,7,10,14,9z"))
    }
    /** @提及（Material alternate_email 24px） */
    val At: ImageVector = materialIcon(name = "HupuIcons.At") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,2C6.48,2 2,6.48 2,12c0,5.52 4.48,10 10,10h5v-2h-5c-4.34,0 -8,-3.66 -8,-8s3.66,-8 8,-8 8,3.66 8,8v1.43c0,0.79 -0.71,1.57 -1.5,1.57S17,14.22 17,13.43V12c0,-2.76 -2.24,-5 -5,-5s-5,2.24 -5,5 2.24,5 5,5c1.38,0 2.64,-0.56 3.54,-1.47 0.65,0.89 1.77,1.47 2.96,1.47 1.97,0 3.5,-1.6 3.5,-3.57V12c0,-5.52 -4.48,-10 -10,-10zM12,15c-1.66,0 -3,-1.34 -3,-3s1.34,-3 3,-3 3,1.34 3,3 -1.34,3 -3,3z"))
    }
    /**
     * 1.191 评论气泡（自绘，取代 Material chat_bubble）。
     * 原 chat_bubble 的气泡体在 24 画布中只占 y2..18（重心 y10），左下角挂着一条 y18..22 的小尾巴，
     * 内容盒被撑到 y2..22；在定高图标槽里居中后，气泡视觉重心比其它图标高约 1.6dp，
     * 真机上表现为「评论图标被顶高、和点亮/收藏/分享不齐」。
     * 新路径把气泡体下移到 y4..20（重心正好落在画布中心 y12），尾巴并入左下角、不再额外撑高，
     * 因此与其余三个图标天然对齐（内容盒仍 20x20，尺寸档位 iconSize 不变）。
     */
    val Comment: ImageVector = materialIcon(name = "HupuIcons.Comment") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M6,4H18A4,4 0 0 1 22,8V16A4,4 0 0 1 18,20H6L2,24V8A4,4 0 0 1 6,4Z"))
    }
    /** 点亮（Material thumb_up 24px） */
    val Light: ImageVector = materialIcon(name = "HupuIcons.Light") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M1,21h4L5,9L1,9v12zM23,10c0,-1.1 -0.9,-2 -2,-2h-6.31l0.95,-4.57 0.03,-0.32c0,-0.41 -0.17,-0.79 -0.44,-1.06L14.17,1 7.59,7.59C7.22,7.95 7,8.45 7,9v10c0,1.1 0.9,2 2,2h9c0.83,0 1.54,-0.5 1.84,-1.22l3.02,-7.05c0.09,-0.23 0.14,-0.47 0.14,-0.73v-2z"))
    }
    /** 点亮·描边版（Lucide thumbs-up，ISC 许可）——消息页「亮了/推荐」入口试用不填充形态 */
    val LightOutlined: ImageVector = materialIcon(name = "HupuIcons.LightOutlined") {
        strokePath("M7 10v12")
        strokePath("M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z")
    }
    /** 播放器·暂停（Material pause 24px） */
    val Pause: ImageVector = materialIcon(name = "HupuIcons.Pause") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M6,19h4V5H6V19zM14,5v14h4V5H14z"))
    }
    /** 播放器·回退（Material replay 24px）：环形箭头 + 圆心留白（数字「15」叠在中心） */
    val Replay: ImageVector = materialIcon(name = "HupuIcons.Replay") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes(REPLAY_PATH))
    }
    /** 播放器·快进：回退箭头绕画布中心做 x 镜像（逐条指令手写转换，避免运行时 group） */
    val Forward: ImageVector = materialIcon(name = "HupuIcons.Forward") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes(FORWARD_PATH))
    }
    /** 播放器·全屏（Material fullscreen 24px） */
    val Fullscreen: ImageVector = materialIcon(name = "HupuIcons.Fullscreen") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes(FULLSCREEN_PATH))
    }
    /** 播放器·退出全屏（Material fullscreen_exit 24px） */
    val FullscreenExit: ImageVector = materialIcon(name = "HupuIcons.FullscreenExit") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes(FULLSCREEN_EXIT_PATH))
    }
    /** 1.374 画中画浮窗（Material picture_in_picture_alt 24px：大屏右下角小窗） */
    val PictureInPicture: ImageVector = materialIcon(name = "HupuIcons.PictureInPicture") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes(PICTURE_IN_PICTURE_PATH))
    }
    /** 1.377 加载失败页（Material cloud_off 24px：云断开 = 网络不可用） */
    val CloudOff: ImageVector = materialIcon(name = "HupuIcons.CloudOff") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes(CLOUD_OFF_PATH))
    }
    /** 播放器·锁定（Material lock 24px） */
    val Lock: ImageVector = materialIcon(name = "HupuIcons.Lock") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes(LOCK_PATH))
    }
    /** 播放器·解锁（Material lock_open 24px） */
    val LockOpen: ImageVector = materialIcon(name = "HupuIcons.LockOpen") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes(LOCK_OPEN_PATH))
    }
    /** 播放器·倍速展开指示（Material expand_less 24px，小号低透明度使用） */
    val ChevronUp: ImageVector = materialIcon(name = "HupuIcons.ChevronUp") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,8l-6,6l1.41,1.41L12,10.83l4.59,4.58L18,14z"))
    }
    /**
     * 搜索·描边放大镜（自绘，Lucide 风格）。
     *
     * 1.2xx（真机反馈：「Material 的 Search 看着像球拍」）：那个图标是**实心**的，
     * 镜面与手柄糊成一块，放大后像羽毛球拍。这里自绘成「细圆环 + 圆头短柄」，
     * 与项目里其它 Lucide 图标（MetaLight / MetaComment）同源，清楚是放大镜。
     */
    val SearchOutlined: ImageVector = materialIcon(name = "HupuIcons.SearchOutlined") {
        strokePath("M19 11a8 8 0 1 1 -16 0a8 8 0 1 1 16 0")
        strokePath("M21 21l-4.35 -4.35")
    }
    /** 消息铃铛（Material notifications 24px） */
    val Bell: ImageVector = materialIcon(name = "HupuIcons.Bell") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,22c1.1,0 2,-0.9 2,-2h-4c0,1.1 0.9,2 2,2zM18,16v-5c0,-3.07 -1.63,-5.64 -4.5,-6.32L13.5,4c0,-0.83 -0.67,-1.5 -1.5,-1.5s-1.5,0.67 -1.5,1.5v0.68C7.64,5.36 6,7.92 6,11v5l-2,2v1h16v-1l-2,-2z"))
    }
    /** 消息铃铛·描边版（Lucide bell，ISC 许可）——「我的」页消息入口试用不填充形态 */
    val BellOutlined: ImageVector = materialIcon(name = "HupuIcons.BellOutlined") {
        strokePath("M10.268 21a2 2 0 0 0 3.464 0")
        strokePath("M3.262 15.326A1 1 0 0 0 4 17h16a1 1 0 0 0 .74-1.673C19.41 13.956 18 12.499 18 8A6 6 0 0 0 6 8c0 4.499-1.411 5.956-2.738 7.326")
    }
    /** 发帖（Material edit 24px 铅笔） */
    val Edit: ImageVector = materialIcon(name = "HupuIcons.Edit") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M3,17.25V21h3.75L17.81,9.94l-3.75,-3.75L3,17.25zM20.71,7.04c0.39,-0.39 0.39,-1.02 0,-1.41l-2.34,-2.34c-0.39,-0.39 -1.02,-0.39 -1.41,0l-1.83,1.83 3.75,3.75 1.83,-1.83z"))
    }
    /** 视频（Material videocam 24px），用于发帖页添加视频 */
    val Videocam: ImageVector = materialIcon(name = "HupuIcons.Videocam") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M17,10.5V7c0,-0.55 -0.45,-1 -1,-1H4c-0.55,0 -1,0.45 -1,1v10c0,0.55 0.45,1 1,1h12c0.55,0 1,-0.45 1,-1v-3.5l4,4v-11l-4,4z"))
    }
    /** 播放三角（Material play_arrow 24px） */
    val PlayArrow: ImageVector = materialIcon(name = "HupuIcons.PlayArrow") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M8,5v14l11,-7z"))
    }
    /** 投票（Material poll 24px），用于发帖页添加投票 */
    val Poll: ImageVector = materialIcon(name = "HupuIcons.Poll") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19,3H5c-1.1,0 -2,0.9 -2,2v14c0,1.1 0.9,2 2,2h14c1.1,0 2,-0.9 2,-2V5c0,-1.1 -0.9,-2 -2,-2zM9,17H7v-7h2v7zM13,17h-2V7h2v10zM17,17h-2v-4h2v4z"))
    }
    /** 1.126 关注（Material add 24px，圆形加号） */
    val Plus: ImageVector = materialIcon(name = "HupuIcons.Plus") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19,13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"))
    }
    /** 1.130 主题模式（Material dark_mode 24px） */
    val DarkMode: ImageVector = materialIcon(name = "HupuIcons.DarkMode") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,3c-4.97,0 -9,4.03 -9,9s4.03,9 9,9c0.46,0 0.92,-0.04 1.36,-0.1c-0.98,-1.37 -1.56,-3.05 -1.56,-4.87c0,-4.54 3.69,-8.23 8.23,-8.23c0.18,0 0.36,0.01 0.54,0.02C19.15,4.75 15.86,3 12,3z"))
    }
    /** 1.130 私信（Material mail 24px，小图标按钮用） */
    val Mail: ImageVector = materialIcon(name = "HupuIcons.Mail") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M20,4H4C2.9,4 2.01,4.9 2.01,6L2,18c0,1.1 0.9,2 2,2h16c1.1,0 2,-0.9 2,-2V6C22,4.9 21.1,4 20,4zM20,8l-8,5l-8,-5V6l8,5l8,-5V8z"))
    }
    /** 1.2xx 默认排序（Material sort 24px，从长到短的横线） */
    val Sort: ImageVector = materialIcon(name = "HupuIcons.Sort") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M3,18h6v-2H3V18zM3,6v2h18V6H3zM3,13h12v-2H3V13z"))
    }
    /** 1.134 关于（Material info 24px） */
    val Info: ImageVector = materialIcon(name = "HupuIcons.Info") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM13,17h-2v-6h2v6zM13,9h-2V7h2v2z"))
    }
    /** 1.2xx 数据同步（Material sync 24px，双箭头循环） */
    val Sync: ImageVector = materialIcon(name = "HupuIcons.Sync") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,4V1L8,5l4,4V6c3.31,0 6,2.69 6,6 0,1.01 -0.25,1.97 -0.7,2.8l1.46,1.46C19.54,15.03 20,13.57 20,12c0,-4.42 -3.58,-8 -8,-8zM12,18c-3.31,0 -6,-2.69 -6,-6 0,-1.01 0.25,-1.97 0.7,-2.8L5.24,7.74C4.46,8.97 4,10.43 4,12c0,4.42 3.58,8 8,8v3l4,-4 -4,-4v3z"))
    }
    /** 1.134 官网（Material public 24px，地球） */
    val Globe: ImageVector = materialIcon(name = "HupuIcons.Globe") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM11,19.93c-3.95,-0.49 -7,-3.85 -7,-7.93 0,-0.62 0.08,-1.21 0.21,-1.79L9,15v1c0,1.1 0.9,2 2,2v1.93zM17.9,17.39c-0.26,-0.81 -1,-1.39 -1.9,-1.39h-1v-3c0,-0.55 -0.45,-1 -1,-1H8v-2h2c0.55,0 1,-0.45 1,-1V7h2c1.1,0 2,-0.9 2,-2v-0.41c2.93,1.19 5,4.06 5,7.41 0,2.08 -0.8,3.97 -2.1,5.39z"))
    }
    /** 1.134 源码/开源许可（Material code 24px） */
    val Code: ImageVector = materialIcon(name = "HupuIcons.Code") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M9.4,16.6L4.8,12l4.6,-4.6L8,6l-6,6 6,6 1.4,-1.4zM14.6,16.6l4.6,-4.6 -4.6,-4.6L16,6l6,6 -6,6 -1.4,-1.4z"))
    }
    /** 1.134 检查更新（Material cloud_download 24px） */
    val CloudDownload: ImageVector = materialIcon(name = "HupuIcons.CloudDownload") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19.35,10.04C18.67,6.59 15.64,4 12,4 9.11,4 6.6,5.64 5.35,8.04 2.34,8.36 0,10.91 0,14c0,3.31 2.69,6 6,6h13c2.76,0 5,-2.24 5,-5 0,-2.64 -2.05,-4.78 -4.65,-4.96zM17,13l-5,5 -5,-5h3V9h4v4h3z"))
    }
    /** 1.158 复制图片地址（Material content_copy 24px）——core 图标集里没有，按项目惯例自绘嵌入 */
    val ContentCopy: ImageVector = materialIcon(name = "HupuIcons.ContentCopy") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M16,1H4C2.9,1 2,1.9 2,3v14h2V3h12V1zM19,5H8C6.9,5 6,5.9 6,7v14c0,1.1 0.9,2 2,2h11c1.1,0 2,-0.9 2,-2V7C21,5.9 20.1,5 19,5zM19,21H8V7h11V21z"))
    }
    /** 1.193 顶栏「更多」（Material more_vert 24px）——用于用户主页三点占位按钮 */
    val MoreVert: ImageVector = materialIcon(name = "HupuIcons.MoreVert") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,8c1.1,0 2,-0.9 2,-2s-0.9,-2 -2,-2 -2,0.9 -2,2 0.9,2 2,2zM12,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM12,16c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2z"))
    }
    /** 1.223 顶栏「更多」横向三点（Material more_horiz 24px）——真机反馈：纵向三点改横向 */
    val MoreHoriz: ImageVector = materialIcon(name = "HupuIcons.MoreHoriz") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M6,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM18,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2zM12,10c-1.1,0 -2,0.9 -2,2s0.9,2 2,2 2,-0.9 2,-2 -0.9,-2 -2,-2z"))
    }
    /** 1.206 关闭（Material close 24px）——用于半屏 sheet 顶部的毛玻璃圆形关闭按钮 */
    val Close: ImageVector = materialIcon(name = "HupuIcons.Close") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19,6.41L17.59,5 12,10.59 6.41,5 5,6.41 10.59,12 5,17.59 6.41,19 12,13.41 17.59,19 19,17.59 13.41,12z"))
    }
    /**
     * 1.354 声音开 / 静音（Material volume_up / volume_off 24px）——播放器控制条静音钮。
     *
     * 与项目其它图标一致：直接嵌入官方 24px path，运行时 addPathNodes 解析，不引扩展图标库。
     */
    val VolumeOn: ImageVector = materialIcon(name = "HupuIcons.VolumeOn") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M3,9v6h4l5,5V4L7,9H3zM16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v8.05c1.48,-0.73 2.5,-2.25 2.5,-4.02zM14,3.23v2.06c2.89,0.86 5,3.54 5,6.71s-2.11,5.85 -5,6.71v2.06c4.01,-0.91 7,-4.49 7,-8.77s-2.99,-7.86 -7,-8.77z"))
    }
    val VolumeOff: ImageVector = materialIcon(name = "HupuIcons.VolumeOff") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M16.5,12c0,-1.77 -1.02,-3.29 -2.5,-4.03v2.21l2.45,2.45c0.03,-0.2 0.05,-0.41 0.05,-0.63zM19,12c0,0.94 -0.2,1.82 -0.54,2.64l1.51,1.51C20.63,14.91 21,13.5 21,12c0,-4.28 -2.99,-7.86 -7,-8.77v2.06c2.89,0.86 5,3.54 5,6.71zM4.27,3L3,4.27 7.73,9H3v6h4l5,5v-6.73l4.25,4.25c-0.67,0.52 -1.42,0.93 -2.25,1.18v2.06c1.38,-0.31 2.63,-0.95 3.69,-1.81L19.73,21 21,19.73 12,10.73l-7.73,-7.73zM12,4L9.91,6.09 12,8.18V4z"))
    }
    /** 1.221 屏蔽 / 拉黑（Material block 24px：圆圈加斜杠）——用于用户主页「拉黑」按钮 */
    val Block: ImageVector = materialIcon(name = "HupuIcons.Block") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12,2C6.48,2 2,6.48 2,12s4.48,10 10,10 10,-4.48 10,-10S17.52,2 12,2zM4,12c0,-4.42 3.58,-8 8,-8 1.85,0 3.55,0.63 4.9,1.69L5.69,16.9C4.63,15.55 4,13.86 4,12zM12,20c-1.85,0 -3.55,-0.63 -4.9,-1.69L18.31,7.1C19.37,8.45 20,10.15 20,12c0,4.42 -3.58,8 -8,8z"))
    }

    // -------------------------------------------------------------------------
    // 1.385：关于页列表条目图标 —— 取自 HarmonyOS Symbol（2.3，wght 400）
    // 字形直接转为 24×24 矢量路径（person / checkmark_shield / doc_text_badge_checkmark /
    // info_circle / paperplane / doc_text），圆头线条与全站描边图标语言一致。
    // -------------------------------------------------------------------------

    /** 关于页「开发人员」（HarmonyOS Symbol: person） */
    val AboutDeveloper: ImageVector = materialIcon(name = "HupuIcons.AboutDeveloper") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M16.68 6.264Q16.68 4.992 16.044 3.912Q15.408 2.832 14.34 2.196Q13.272 1.56 12 1.56Q10.704 1.56 9.624 2.196Q8.544 2.832 7.92 3.912Q7.296 4.992 7.296 6.264Q7.296 7.536 7.92 8.616Q8.544 9.696 9.624 10.332Q10.704 10.968 12 10.968Q13.272 10.968 14.34 10.332Q15.408 9.696 16.044 8.616Q16.68 7.536 16.68 6.264ZM15.192 6.264Q15.192 7.128 14.76 7.86Q14.328 8.592 13.596 9.024Q12.864 9.456 12 9.456Q11.136 9.456 10.392 9.024Q9.648 8.592 9.216 7.86Q8.784 7.128 8.784 6.264Q8.784 5.4 9.216 4.656Q9.648 3.912 10.392 3.48Q11.136 3.048 12 3.048Q12.864 3.048 13.596 3.48Q14.328 3.912 14.76 4.656Q15.192 5.4 15.192 6.264ZM21.168 19.632Q21.168 17.592 19.92 15.876Q18.672 14.16 16.728 13.164Q14.784 12.168 12.792 12.168H11.184Q9.192 12.168 7.248 13.164Q5.304 14.16 4.068 15.876Q2.832 17.592 2.832 19.632Q2.832 20.304 3.156 20.856Q3.48 21.408 4.032 21.732Q4.584 22.056 5.232 22.056H18.744Q19.416 22.056 19.968 21.732Q20.52 21.408 20.844 20.856Q21.168 20.304 21.168 19.632ZM19.656 19.632Q19.656 20.016 19.392 20.292Q19.128 20.568 18.744 20.568H5.256Q4.872 20.568 4.596 20.292Q4.32 20.016 4.32 19.632Q4.32 18.024 5.352 16.656Q6.384 15.288 7.992 14.484Q9.6 13.68 11.208 13.68H12.792Q14.4 13.68 15.996 14.484Q17.592 15.288 18.624 16.656Q19.656 18.024 19.656 19.632Z"))
    }

    /** 关于页「用户隐私与协议」（HarmonyOS Symbol: checkmark_shield） */
    val AboutPrivacy: ImageVector = materialIcon(name = "HupuIcons.AboutPrivacy") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12.096 15.192 17.28 10.008Q17.496 9.792 17.496 9.48Q17.496 9.168 17.28 8.928Q17.04 8.712 16.74 8.712Q16.44 8.712 16.2 8.928L11.04 14.112Q10.92 14.232 10.728 14.232Q10.536 14.232 10.416 14.112L7.776 11.472Q7.56 11.256 7.248 11.256Q6.936 11.256 6.72 11.472Q6.504 11.688 6.504 12Q6.504 12.312 6.72 12.528L9.36 15.192Q9.96 15.744 10.728 15.744Q11.112 15.744 11.46 15.6Q11.808 15.456 12.096 15.192ZM12.6 22.92Q15.168 22.152 17.148 20.424Q19.128 18.696 20.208 16.308Q21.288 13.92 21.288 11.232V6.432Q21.288 5.808 20.976 5.304Q20.664 4.8 20.112 4.56L12.96 1.2Q12.504 1.008 12.012 1.008Q11.52 1.008 11.064 1.2L3.888 4.56Q3.36 4.8 3.036 5.292Q2.712 5.784 2.712 6.408V11.208Q2.712 13.848 3.816 16.248Q4.92 18.648 6.9 20.4Q8.88 22.152 11.424 22.92Q11.688 22.992 12.036 22.992Q12.384 22.992 12.6 22.92ZM4.2 11.208V6.408Q4.2 6.24 4.284 6.108Q4.368 5.976 4.512 5.904L11.688 2.544Q11.832 2.496 12.012 2.496Q12.192 2.496 12.336 2.544L19.488 5.904Q19.632 5.976 19.716 6.108Q19.8 6.24 19.8 6.408V11.208Q19.8 13.56 18.84 15.66Q17.88 17.76 16.164 19.284Q14.448 20.808 12.192 21.48Q12 21.528 11.856 21.48Q9.648 20.808 7.896 19.272Q6.144 17.736 5.172 15.624Q4.2 13.512 4.2 11.208Z"))
    }

    /** 关于页「开源许可」（HarmonyOS Symbol: doc_text_badge_checkmark） */
    val AboutLicense: ImageVector = materialIcon(name = "HupuIcons.AboutLicense") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M17.232 7.008Q17.232 6.696 17.016 6.468Q16.8 6.24 16.488 6.24H7.536Q7.224 6.24 6.996 6.456Q6.768 6.672 6.768 7.008Q6.768 7.32 6.996 7.536Q7.224 7.752 7.536 7.752H16.488Q16.8 7.752 17.016 7.536Q17.232 7.32 17.232 7.008ZM14.064 11.16Q14.064 10.848 13.848 10.632Q13.632 10.416 13.32 10.416H7.536Q7.224 10.416 6.996 10.632Q6.768 10.848 6.768 11.16Q6.768 11.472 6.996 11.688Q7.224 11.904 7.536 11.904H13.32Q13.632 11.904 13.848 11.688Q14.064 11.472 14.064 11.16ZM17.808 22.992Q18.888 22.992 19.812 22.452Q20.736 21.912 21.276 21Q21.816 20.088 21.816 19.008Q21.816 17.928 21.276 17.004Q20.736 16.08 19.812 15.54Q18.888 15 17.808 15Q16.728 15 15.804 15.54Q14.88 16.08 14.34 17.004Q13.8 17.928 13.8 19.008Q13.8 20.088 14.34 21Q14.88 21.912 15.804 22.452Q16.728 22.992 17.808 22.992ZM16.584 20.424 15.456 19.296Q15.312 19.128 15.312 18.924Q15.312 18.72 15.456 18.576Q15.624 18.432 15.828 18.432Q16.032 18.432 16.176 18.576L17.208 19.608L19.248 17.568Q19.368 17.424 19.584 17.424Q19.8 17.424 19.944 17.568Q20.088 17.736 20.088 17.94Q20.088 18.144 19.944 18.288L17.808 20.424Q17.568 20.664 17.208 20.664Q16.848 20.664 16.584 20.424ZM6 22.992H14.304Q13.944 22.656 13.644 22.284Q13.344 21.912 13.104 21.48H6Q5.4 21.48 4.956 21.036Q4.512 20.592 4.512 19.992V3.984Q4.512 3.36 4.956 2.928Q5.4 2.496 6 2.496H18Q18.624 2.496 19.068 2.928Q19.512 3.36 19.512 3.984V13.992Q20.304 14.232 21 14.784V3.984Q21 3.168 20.592 2.484Q20.184 1.8 19.5 1.392Q18.816 0.984 18 0.984H6Q5.184 0.984 4.5 1.392Q3.816 1.8 3.408 2.484Q3 3.168 3 3.984V19.992Q3 20.808 3.408 21.492Q3.816 22.176 4.5 22.584Q5.184 22.992 6 22.992Z"))
    }

    /** 关于页「免责声明」（HarmonyOS Symbol: info_circle） */
    val AboutDisclaimer: ImageVector = materialIcon(name = "HupuIcons.AboutDisclaimer") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M22.992 12Q22.992 9.024 21.516 6.492Q20.04 3.96 17.508 2.484Q14.976 1.008 12 1.008Q9.024 1.008 6.492 2.496Q3.96 3.984 2.484 6.504Q1.008 9.024 1.008 12Q1.008 14.976 2.484 17.496Q3.96 20.016 6.492 21.504Q9.024 22.992 12 22.992Q14.976 22.992 17.508 21.516Q20.04 20.04 21.516 17.508Q22.992 14.976 22.992 12ZM12 2.496Q14.568 2.496 16.752 3.78Q18.936 5.064 20.22 7.248Q21.504 9.432 21.504 12Q21.504 14.568 20.22 16.752Q18.936 18.936 16.752 20.22Q14.568 21.504 12 21.504Q9.408 21.504 7.224 20.22Q5.04 18.936 3.768 16.752Q2.496 14.568 2.496 12Q2.496 9.432 3.768 7.248Q5.04 5.064 7.224 3.78Q9.408 2.496 12 2.496ZM12 8.28Q12.528 8.28 12.888 7.908Q13.248 7.536 13.248 7.032Q13.248 6.504 12.888 6.132Q12.528 5.76 12 5.76Q11.472 5.76 11.112 6.132Q10.752 6.504 10.752 7.032Q10.752 7.536 11.112 7.908Q11.472 8.28 12 8.28ZM12 18.216Q12.408 18.216 12.708 17.916Q13.008 17.616 13.008 17.208V10.464Q13.008 10.056 12.708 9.768Q12.408 9.48 12 9.48Q11.592 9.48 11.292 9.768Q10.992 10.056 10.992 10.464V17.208Q10.992 17.616 11.292 17.916Q11.592 18.216 12 18.216Z"))
    }

    /** 关于页「Telegram」（HarmonyOS Symbol: paperplane） */
    val AboutTelegram: ImageVector = materialIcon(name = "HupuIcons.AboutTelegram") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M13.32 2.472Q13.104 2.136 12.744 1.944Q12.384 1.752 12 1.752Q11.592 1.752 11.208 1.992Q10.824 2.232 10.632 2.64L2.928 20.112Q2.64 20.784 2.916 21.336Q3.192 21.888 3.792 22.104Q4.392 22.32 4.944 22.08L12 18.744L19.056 22.08Q19.608 22.32 20.208 22.104Q20.808 21.888 21.084 21.336Q21.36 20.784 21.048 20.112L13.392 2.64ZM11.688 5.808 11.016 17.544 4.296 20.712 12 3.264 19.68 20.712 12.96 17.52 12.288 5.808Q12.288 5.616 12.132 5.544Q11.976 5.472 11.832 5.544Q11.688 5.616 11.688 5.808Z"))
    }

    /** 关于页「崩溃日志」（HarmonyOS Symbol: doc_text） */
    val AboutCrashLog: ImageVector = materialIcon(name = "HupuIcons.AboutCrashLog") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M13.896 1.008H6.216Q5.352 1.008 4.608 1.452Q3.864 1.896 3.42 2.64Q2.976 3.384 2.976 4.248V19.752Q2.976 20.64 3.42 21.384Q3.864 22.128 4.608 22.56Q5.352 22.992 6.216 22.992H17.76Q18.648 22.992 19.392 22.56Q20.136 22.128 20.58 21.384Q21.024 20.64 21.024 19.752V8.112Q21.024 7.248 20.4 6.624L15.384 1.608Q14.784 1.008 13.896 1.008ZM14.736 6.48V3.096L18.888 7.248H15.48Q15.168 7.248 14.952 7.02Q14.736 6.792 14.736 6.48ZM4.464 19.752V4.248Q4.464 3.528 4.98 3.012Q5.496 2.496 6.216 2.496H13.224V6.48Q13.224 7.104 13.524 7.62Q13.824 8.136 14.34 8.436Q14.856 8.736 15.48 8.736H19.512V19.752Q19.512 20.472 18.996 20.988Q18.48 21.504 17.76 21.504H6.216Q5.496 21.504 4.98 20.988Q4.464 20.472 4.464 19.752ZM12.288 11.256Q12.288 10.944 12.06 10.716Q11.832 10.488 11.52 10.488H7.512Q7.224 10.488 6.996 10.716Q6.768 10.944 6.768 11.256Q6.768 11.568 6.996 11.784Q7.224 12 7.512 12H11.52Q11.832 12 12.06 11.784Q12.288 11.568 12.288 11.256ZM6.768 15.504Q6.768 15.816 6.996 16.032Q7.224 16.248 7.512 16.248H16.488Q16.8 16.248 17.016 16.032Q17.232 15.816 17.232 15.504Q17.232 15.192 17.016 14.976Q16.8 14.76 16.488 14.76H7.512Q7.224 14.76 6.996 14.976Q6.768 15.192 6.768 15.504Z"))
    }

    // -------------------------------------------------------------------------
    // 1.386：底部导航栏 / 「我的」页图标 —— 取自 HarmonyOS Symbol（2.3，wght 400）
    // 字形直接转为 24×24 矢量路径；底部 Tab 未选中用线性版、选中用填充版。
    // -------------------------------------------------------------------------

    /** 首页（HarmonyOS Symbol: house，U+F0027） */
    val HmHome: ImageVector = materialIcon(name = "HupuIcons.HmHome") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19.248 12.768V19.992Q19.248 20.304 19.02 20.52Q18.792 20.736 18.48 20.736H15.72V16.44Q15.72 15.432 15.216 14.58Q14.712 13.728 13.86 13.224Q13.008 12.72 12 12.72Q10.968 12.72 10.116 13.224Q9.264 13.728 8.76 14.58Q8.256 15.432 8.256 16.44V20.736H5.472Q5.184 20.736 4.956 20.508Q4.728 20.28 4.728 19.968V12.768Q4.728 12.456 4.512 12.228Q4.296 12 3.984 12Q3.672 12 3.456 12.228Q3.24 12.456 3.24 12.768V19.968Q3.24 20.592 3.54 21.108Q3.84 21.624 4.356 21.924Q4.872 22.224 5.472 22.224H18.48Q19.08 22.224 19.596 21.924Q20.112 21.624 20.424 21.108Q20.736 20.592 20.736 19.992V12.768Q20.736 12.456 20.52 12.228Q20.304 12 19.992 12Q19.68 12 19.464 12.228Q19.248 12.456 19.248 12.768ZM12 14.208Q12.912 14.208 13.572 14.868Q14.232 15.528 14.232 16.44V20.736H9.768V16.44Q9.768 15.528 10.428 14.868Q11.088 14.208 12 14.208ZM22.512 10.392 14.448 2.76Q13.776 2.112 12.888 1.884Q12 1.656 11.112 1.884Q10.224 2.112 9.552 2.76L1.512 10.392Q1.272 10.608 1.272 10.92Q1.272 11.232 1.488 11.472Q1.68 11.664 2.016 11.676Q2.352 11.688 2.544 11.496L10.608 3.84Q11.208 3.264 12.012 3.264Q12.816 3.264 13.416 3.84L21.48 11.472Q21.696 11.688 22.008 11.688Q22.32 11.688 22.536 11.448Q22.728 11.232 22.728 10.92Q22.728 10.608 22.512 10.392Z"))
    }

    /** 首页·选中（HarmonyOS Symbol: house_fill，U+F0026） */
    val HmHomeFill: ImageVector = materialIcon(name = "HupuIcons.HmHomeFill") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M2.544 11.496 10.608 3.84Q11.208 3.264 12.012 3.264Q12.816 3.264 13.416 3.84L21.48 11.472Q21.696 11.688 22.008 11.688Q22.32 11.688 22.536 11.448Q22.728 11.232 22.728 10.92Q22.728 10.608 22.512 10.392L14.448 2.76Q13.776 2.112 12.888 1.884Q12 1.656 11.112 1.884Q10.224 2.112 9.552 2.76L1.512 10.392Q1.272 10.608 1.272 10.92Q1.272 11.232 1.488 11.472Q1.68 11.664 2.016 11.676Q2.352 11.688 2.544 11.496ZM14.88 6.864 13.056 5.16Q12.6 4.728 11.988 4.728Q11.376 4.728 10.92 5.16L3.648 12.072Q3.456 12.264 3.36 12.504Q3.264 12.744 3.264 12.984V19.992Q3.264 20.616 3.564 21.132Q3.864 21.648 4.38 21.948Q4.896 22.248 5.52 22.248H18.504Q19.104 22.248 19.62 21.948Q20.136 21.648 20.436 21.132Q20.736 20.616 20.736 19.992V12.96Q20.736 12.696 20.64 12.468Q20.544 12.24 20.376 12.072Q17.64 9.456 14.88 6.864ZM9.024 20.736V16.176Q9.024 15.048 9.888 14.256Q10.752 13.464 12 13.464Q13.248 13.464 14.112 14.256Q14.976 15.048 14.976 16.176V20.736Z"))
    }

    /** 专区（HarmonyOS Symbol: square_grid_2x2，U+F00E3） */
    val HmGrid: ImageVector = materialIcon(name = "HupuIcons.HmGrid") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M21.744 8.496V4.992Q21.744 4.248 21.372 3.612Q21 2.976 20.376 2.604Q19.752 2.232 19.008 2.232H15.504Q14.76 2.232 14.124 2.604Q13.488 2.976 13.116 3.612Q12.744 4.248 12.744 4.992V8.496Q12.744 9.24 13.116 9.864Q13.488 10.488 14.124 10.86Q14.76 11.232 15.504 11.232H19.008Q19.752 11.232 20.376 10.86Q21 10.488 21.372 9.864Q21.744 9.24 21.744 8.496ZM20.256 4.992V8.496Q20.256 9 19.884 9.372Q19.512 9.744 19.008 9.744H15.504Q14.976 9.744 14.616 9.372Q14.256 9 14.256 8.496V4.992Q14.256 4.464 14.616 4.104Q14.976 3.744 15.504 3.744H19.008Q19.512 3.744 19.884 4.104Q20.256 4.464 20.256 4.992ZM21.744 18.984V15.48Q21.744 14.736 21.372 14.112Q21 13.488 20.376 13.116Q19.752 12.744 19.008 12.744H15.504Q14.76 12.744 14.124 13.116Q13.488 13.488 13.116 14.112Q12.744 14.736 12.744 15.48V18.984Q12.744 19.728 13.116 20.364Q13.488 21 14.124 21.372Q14.76 21.744 15.504 21.744H19.008Q19.752 21.744 20.376 21.372Q21 21 21.372 20.364Q21.744 19.728 21.744 18.984ZM20.256 15.48V18.984Q20.256 19.512 19.884 19.872Q19.512 20.232 19.008 20.232H15.504Q14.976 20.232 14.616 19.872Q14.256 19.512 14.256 18.984V15.48Q14.256 14.976 14.616 14.604Q14.976 14.232 15.504 14.232H19.008Q19.512 14.232 19.884 14.604Q20.256 14.976 20.256 15.48ZM11.256 18.984V15.48Q11.256 14.736 10.884 14.112Q10.512 13.488 9.876 13.116Q9.24 12.744 8.496 12.744H4.992Q4.248 12.744 3.624 13.116Q3 13.488 2.628 14.112Q2.256 14.736 2.256 15.48V18.984Q2.256 19.728 2.628 20.364Q3 21 3.624 21.372Q4.248 21.744 4.992 21.744H8.496Q9.24 21.744 9.876 21.372Q10.512 21 10.884 20.364Q11.256 19.728 11.256 18.984ZM9.744 15.48V18.984Q9.744 19.512 9.384 19.872Q9.024 20.232 8.496 20.232H4.992Q4.488 20.232 4.116 19.872Q3.744 19.512 3.744 18.984V15.48Q3.744 14.976 4.116 14.604Q4.488 14.232 4.992 14.232H8.496Q9.024 14.232 9.384 14.604Q9.744 14.976 9.744 15.48ZM11.256 8.496V4.992Q11.256 4.248 10.884 3.612Q10.512 2.976 9.876 2.604Q9.24 2.232 8.496 2.232H4.992Q4.248 2.232 3.624 2.604Q3 2.976 2.628 3.612Q2.256 4.248 2.256 4.992V8.496Q2.256 9.24 2.628 9.864Q3 10.488 3.624 10.86Q4.248 11.232 4.992 11.232H8.496Q9.24 11.232 9.876 10.86Q10.512 10.488 10.884 9.864Q11.256 9.24 11.256 8.496ZM9.744 4.992V8.496Q9.744 9 9.384 9.372Q9.024 9.744 8.496 9.744H4.992Q4.488 9.744 4.116 9.372Q3.744 9 3.744 8.496V4.992Q3.744 4.464 4.116 4.104Q4.488 3.744 4.992 3.744H8.496Q9.024 3.744 9.384 4.104Q9.744 4.464 9.744 4.992Z"))
    }

    /** 专区·选中（HarmonyOS Symbol: square_fill_grid_2x2，U+F004B） */
    val HmGridFill: ImageVector = materialIcon(name = "HupuIcons.HmGridFill") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M21.744 8.496V4.992Q21.744 4.248 21.372 3.624Q21 3 20.376 2.628Q19.752 2.256 19.008 2.256H15.504Q14.76 2.256 14.124 2.628Q13.488 3 13.116 3.624Q12.744 4.248 12.744 4.992V8.496Q12.744 9.24 13.116 9.876Q13.488 10.512 14.124 10.884Q14.76 11.256 15.504 11.256H19.008Q19.752 11.256 20.376 10.884Q21 10.512 21.372 9.876Q21.744 9.24 21.744 8.496ZM21.744 19.008V15.504Q21.744 14.76 21.372 14.124Q21 13.488 20.376 13.116Q19.752 12.744 19.008 12.744H15.504Q14.76 12.744 14.124 13.116Q13.488 13.488 13.116 14.124Q12.744 14.76 12.744 15.504V19.008Q12.744 19.752 13.116 20.376Q13.488 21 14.124 21.372Q14.76 21.744 15.504 21.744H19.008Q19.752 21.744 20.376 21.372Q21 21 21.372 20.376Q21.744 19.752 21.744 19.008ZM11.256 19.008V15.504Q11.256 14.76 10.884 14.124Q10.512 13.488 9.876 13.116Q9.24 12.744 8.496 12.744H4.992Q4.248 12.744 3.624 13.116Q3 13.488 2.628 14.124Q2.256 14.76 2.256 15.504V19.008Q2.256 19.752 2.628 20.376Q3 21 3.624 21.372Q4.248 21.744 4.992 21.744H8.496Q9.24 21.744 9.876 21.372Q10.512 21 10.884 20.376Q11.256 19.752 11.256 19.008ZM11.232 8.496V4.992Q11.232 4.248 10.86 3.624Q10.488 3 9.864 2.628Q9.24 2.256 8.496 2.256H4.992Q4.248 2.256 3.612 2.628Q2.976 3 2.604 3.624Q2.232 4.248 2.232 4.992V8.496Q2.232 9.24 2.604 9.876Q2.976 10.512 3.612 10.884Q4.248 11.256 4.992 11.256H8.496Q9.24 11.256 9.864 10.884Q10.488 10.512 10.86 9.876Q11.232 9.24 11.232 8.496Z"))
    }

    /** 评分（HarmonyOS Symbol: star，U+F004E） */
    val HmStar: ImageVector = materialIcon(name = "HupuIcons.HmStar") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19.248 20.328 17.904 14.856Q17.808 14.496 17.916 14.16Q18.024 13.824 18.312 13.632L22.56 10.032Q22.872 9.816 22.98 9.456Q23.088 9.096 22.968 8.736Q22.872 8.4 22.56 8.172Q22.248 7.944 21.888 7.92L16.344 7.488Q15.984 7.464 15.696 7.26Q15.408 7.056 15.288 6.744L13.152 1.512Q12.984 1.176 12.672 0.972Q12.36 0.768 12 0.768Q11.64 0.768 11.328 0.972Q11.016 1.176 10.848 1.512L8.712 6.744Q8.592 7.056 8.304 7.26Q8.016 7.464 7.656 7.488L2.112 7.92Q1.752 7.944 1.44 8.172Q1.128 8.4 1.032 8.736Q0.912 9.096 1.02 9.456Q1.128 9.816 1.44 10.032L5.688 13.632Q5.952 13.872 6.072 14.196Q6.192 14.52 6.096 14.856L4.752 20.328Q4.656 20.712 4.788 21.072Q4.92 21.432 5.232 21.6Q5.544 21.816 5.916 21.828Q6.288 21.84 6.6 21.624L11.328 18.576Q11.64 18.384 11.988 18.384Q12.336 18.384 12.648 18.576L17.376 21.624Q17.664 21.816 18.072 21.804Q18.48 21.792 18.768 21.6Q19.08 21.408 19.212 21.06Q19.344 20.712 19.248 20.328ZM10.128 7.32 12 2.808 13.872 7.32Q14.208 8.064 14.832 8.52Q15.456 8.976 16.248 9L21 9.384L17.328 12.432Q16.728 12.912 16.488 13.68Q16.248 14.448 16.416 15.24L17.568 19.92L13.512 17.304Q12.816 16.848 12.012 16.848Q11.208 16.848 10.512 17.304L6.432 19.92L7.608 15.24Q7.776 14.448 7.524 13.68Q7.272 12.912 6.672 12.432L3 9.384L7.752 9Q8.568 8.976 9.192 8.52Q9.816 8.064 10.128 7.32Z"))
    }

    /** 评分·选中（HarmonyOS Symbol: star_fill，U+F0009） */
    val HmStarFill: ImageVector = materialIcon(name = "HupuIcons.HmStarFill") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19.248 20.328 17.904 14.856Q17.808 14.496 17.916 14.16Q18.024 13.824 18.312 13.632L22.56 10.032Q22.872 9.816 22.98 9.456Q23.088 9.096 22.968 8.736Q22.872 8.4 22.56 8.172Q22.248 7.944 21.888 7.92L16.344 7.488Q15.984 7.464 15.696 7.26Q15.408 7.056 15.288 6.744L13.152 1.512Q12.984 1.176 12.672 0.972Q12.36 0.768 12 0.768Q11.64 0.768 11.328 0.972Q11.016 1.176 10.848 1.512L8.712 6.744Q8.592 7.056 8.304 7.26Q8.016 7.464 7.656 7.488L2.112 7.92Q1.752 7.944 1.44 8.172Q1.128 8.4 1.032 8.736Q0.912 9.096 1.02 9.456Q1.128 9.816 1.44 10.032L5.688 13.632Q5.952 13.872 6.072 14.196Q6.192 14.52 6.096 14.856L4.752 20.328Q4.656 20.712 4.788 21.072Q4.92 21.432 5.232 21.6Q5.544 21.816 5.916 21.828Q6.288 21.84 6.6 21.624L11.328 18.576Q11.64 18.384 11.988 18.384Q12.336 18.384 12.648 18.576L17.376 21.624Q17.664 21.816 18.072 21.804Q18.48 21.792 18.768 21.6Q19.08 21.408 19.212 21.06Q19.344 20.712 19.248 20.328Z"))
    }

    /** 我的（HarmonyOS Symbol: person，U+F05E5） */
    val HmPerson: ImageVector = materialIcon(name = "HupuIcons.HmPerson") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M16.68 6.264Q16.68 4.992 16.044 3.912Q15.408 2.832 14.34 2.196Q13.272 1.56 12 1.56Q10.704 1.56 9.624 2.196Q8.544 2.832 7.92 3.912Q7.296 4.992 7.296 6.264Q7.296 7.536 7.92 8.616Q8.544 9.696 9.624 10.332Q10.704 10.968 12 10.968Q13.272 10.968 14.34 10.332Q15.408 9.696 16.044 8.616Q16.68 7.536 16.68 6.264ZM15.192 6.264Q15.192 7.128 14.76 7.86Q14.328 8.592 13.596 9.024Q12.864 9.456 12 9.456Q11.136 9.456 10.392 9.024Q9.648 8.592 9.216 7.86Q8.784 7.128 8.784 6.264Q8.784 5.4 9.216 4.656Q9.648 3.912 10.392 3.48Q11.136 3.048 12 3.048Q12.864 3.048 13.596 3.48Q14.328 3.912 14.76 4.656Q15.192 5.4 15.192 6.264ZM21.168 19.632Q21.168 17.592 19.92 15.876Q18.672 14.16 16.728 13.164Q14.784 12.168 12.792 12.168H11.184Q9.192 12.168 7.248 13.164Q5.304 14.16 4.068 15.876Q2.832 17.592 2.832 19.632Q2.832 20.304 3.156 20.856Q3.48 21.408 4.032 21.732Q4.584 22.056 5.232 22.056H18.744Q19.416 22.056 19.968 21.732Q20.52 21.408 20.844 20.856Q21.168 20.304 21.168 19.632ZM19.656 19.632Q19.656 20.016 19.392 20.292Q19.128 20.568 18.744 20.568H5.256Q4.872 20.568 4.596 20.292Q4.32 20.016 4.32 19.632Q4.32 18.024 5.352 16.656Q6.384 15.288 7.992 14.484Q9.6 13.68 11.208 13.68H12.792Q14.4 13.68 15.996 14.484Q17.592 15.288 18.624 16.656Q19.656 18.024 19.656 19.632Z"))
    }

    /** 我的·选中（HarmonyOS Symbol: person_fill，U+F05E1） */
    val HmPersonFill: ImageVector = materialIcon(name = "HupuIcons.HmPersonFill") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M16.68 6.264Q16.68 4.992 16.044 3.912Q15.408 2.832 14.34 2.196Q13.272 1.56 12 1.56Q10.704 1.56 9.624 2.196Q8.544 2.832 7.92 3.912Q7.296 4.992 7.296 6.264Q7.296 7.536 7.92 8.616Q8.544 9.696 9.624 10.332Q10.704 10.968 12 10.968Q13.272 10.968 14.34 10.332Q15.408 9.696 16.044 8.616Q16.68 7.536 16.68 6.264ZM21.168 19.632Q21.168 17.592 19.92 15.876Q18.672 14.16 16.728 13.164Q14.784 12.168 12.792 12.168H11.184Q9.192 12.168 7.248 13.164Q5.304 14.16 4.068 15.876Q2.832 17.592 2.832 19.632Q2.832 20.304 3.156 20.856Q3.48 21.408 4.032 21.732Q4.584 22.056 5.232 22.056H18.744Q19.416 22.056 19.968 21.732Q20.52 21.408 20.844 20.856Q21.168 20.304 21.168 19.632Z"))
    }

    /** 搜索（底栏搜索按钮）（HarmonyOS Symbol: magnifyingglass，U+F0029） */
    val HmSearch: ImageVector = materialIcon(name = "HupuIcons.HmSearch") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19.128 10.68Q19.128 8.376 17.976 6.42Q16.824 4.464 14.868 3.324Q12.912 2.184 10.608 2.184Q8.304 2.184 6.348 3.324Q4.392 4.464 3.252 6.42Q2.112 8.376 2.112 10.68Q2.112 12.984 3.252 14.94Q4.392 16.896 6.348 18.036Q8.304 19.176 10.608 19.176Q12.168 19.176 13.572 18.648Q14.976 18.12 16.128 17.16L20.592 21.6Q20.808 21.816 21.12 21.816Q21.432 21.816 21.648 21.6Q21.864 21.384 21.864 21.072Q21.864 20.76 21.648 20.544L17.184 16.08Q18.096 14.952 18.612 13.56Q19.128 12.168 19.128 10.68ZM10.608 3.672Q12.504 3.672 14.112 4.62Q15.72 5.568 16.668 7.176Q17.616 8.784 17.616 10.68Q17.616 12.576 16.668 14.184Q15.72 15.792 14.112 16.74Q12.504 17.688 10.608 17.688Q8.712 17.688 7.116 16.74Q5.52 15.792 4.572 14.184Q3.624 12.576 3.624 10.68Q3.624 8.784 4.572 7.176Q5.52 5.568 7.116 4.62Q8.712 3.672 10.608 3.672Z"))
    }

    /** 发帖（HarmonyOS Symbol: square_and_pencil，U+F0073） */
    val HmEdit: ImageVector = materialIcon(name = "HupuIcons.HmEdit") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M10.32 14.112 12.12 13.104Q12.312 12.984 12.48 12.864L12.648 12.744L11.28 11.4L11.136 11.616Q11.064 11.712 11.028 11.772Q10.992 11.832 10.92 11.928L9.912 13.704Q9.84 13.824 9.888 13.944Q9.936 14.064 10.068 14.112Q10.2 14.16 10.32 14.112ZM21.024 1.488 12.024 10.488 11.928 10.584Q11.856 10.68 11.76 10.8L13.224 12.264Q13.344 12.192 13.536 12L22.536 3Q22.872 2.688 22.872 2.244Q22.872 1.8 22.536 1.488Q22.224 1.176 21.78 1.176Q21.336 1.176 21.024 1.488ZM6.12 21.6H17.616Q18.624 21.6 19.488 21.096Q20.352 20.592 20.856 19.728Q21.36 18.864 21.36 17.856V6.36Q21.36 6.048 21.336 5.88L19.872 7.344V7.68V17.832Q19.872 18.768 19.2 19.428Q18.528 20.088 17.616 20.088H6.12Q5.184 20.088 4.524 19.428Q3.864 18.768 3.864 17.832V6.36Q3.864 5.424 4.524 4.764Q5.184 4.104 6.12 4.104H16.416Q16.56 4.104 16.704 4.104L18.168 2.664Q17.784 2.616 17.616 2.616H6.12Q5.088 2.616 4.224 3.12Q3.36 3.624 2.856 4.488Q2.352 5.352 2.352 6.36V17.856Q2.352 18.864 2.856 19.728Q3.36 20.592 4.224 21.096Q5.088 21.6 6.12 21.6Z"))
    }

    /** 消息（HarmonyOS Symbol: bell，U+F01D5） */
    val HmBell: ImageVector = materialIcon(name = "HupuIcons.HmBell") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M9.144 20.28Q9.24 21.36 10.056 22.116Q10.872 22.872 12 22.872Q13.104 22.872 13.92 22.116Q14.736 21.36 14.808 20.28Q14.808 20.184 14.76 20.124Q14.712 20.064 14.616 20.064H9.36Q9.264 20.064 9.204 20.124Q9.144 20.184 9.144 20.28ZM19.632 14.16V9.792Q19.632 8.256 19.02 6.864Q18.408 5.472 17.304 4.428Q16.2 3.384 14.76 2.856L14.568 2.808Q14.4 2.76 14.232 2.712Q14.04 1.992 13.416 1.536Q12.792 1.08 12 1.08Q11.184 1.08 10.56 1.548Q9.936 2.016 9.744 2.712Q8.424 3.12 7.536 3.792Q6.048 4.848 5.196 6.468Q4.344 8.088 4.344 9.912V14.16Q4.344 14.472 4.26 14.736Q4.176 15 3.984 15.24L3.336 16.056Q3.024 16.464 2.976 16.956Q2.928 17.448 3.144 17.904Q3.384 18.36 3.804 18.624Q4.224 18.888 4.728 18.888H19.224Q19.728 18.888 20.148 18.624Q20.568 18.36 20.808 17.904Q21.024 17.424 20.976 16.932Q20.928 16.44 20.616 16.032L19.992 15.24Q19.824 15 19.728 14.736Q19.632 14.472 19.632 14.16ZM19.416 17.304Q19.368 17.328 19.332 17.352Q19.296 17.376 19.248 17.376H4.728Q4.656 17.376 4.596 17.328Q4.536 17.28 4.488 17.232Q4.488 17.184 4.464 17.16Q4.464 17.04 4.512 16.968L5.16 16.152Q5.856 15.264 5.856 14.16V9.888Q5.856 8.448 6.528 7.152Q7.2 5.856 8.4 4.992Q9.192 4.44 10.104 4.152Q11.016 3.864 11.976 3.864Q13.08 3.864 14.256 4.272Q15.984 4.872 17.052 6.396Q18.12 7.92 18.12 9.768V14.16Q18.12 15.264 18.792 16.152L19.416 16.944Q19.488 17.016 19.488 17.1Q19.488 17.184 19.464 17.232Q19.44 17.256 19.416 17.304Z"))
    }

    /** 右箭头（HarmonyOS Symbol: chevron_right，U+F00D9） */
    val HmChevronRight: ImageVector = materialIcon(name = "HupuIcons.HmChevronRight") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M3.864 18 9.144 12.648 9.24 12.552Q9.456 12.264 9.456 11.88Q9.456 11.4 9.144 11.112L3.864 5.736Q3.648 5.52 3.336 5.52Q3.024 5.52 2.808 5.736Q2.616 5.928 2.604 6.216Q2.592 6.504 2.76 6.744L2.808 6.792L7.824 11.88L2.784 16.944Q2.568 17.16 2.568 17.472Q2.568 17.784 2.784 18Q3.072 18.24 3.36 18.24Q3.648 18.24 3.864 18Z"))
    }

    /** 自定义事项（HarmonyOS Symbol: slider_horizontal_2，U+F0072） */
    val HmSliders: ImageVector = materialIcon(name = "HupuIcons.HmSliders") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M16.824 7.368Q16.824 7.848 16.488 8.184Q16.152 8.52 15.672 8.52Q15.192 8.52 14.868 8.208Q14.544 7.896 14.52 7.416Q14.544 6.936 14.88 6.576Q15.216 6.216 15.672 6.216Q16.152 6.216 16.488 6.552Q16.824 6.888 16.824 7.368ZM15.672 10.032Q16.56 10.032 17.256 9.492Q17.952 8.952 18.192 8.112H21.576Q21.888 8.112 22.104 7.896Q22.32 7.68 22.32 7.368Q22.32 7.056 22.104 6.84Q21.888 6.624 21.576 6.624H18.192Q17.952 5.784 17.256 5.244Q16.56 4.704 15.672 4.704Q14.76 4.704 14.076 5.244Q13.392 5.784 13.128 6.624H2.4Q2.088 6.624 1.872 6.84Q1.656 7.056 1.656 7.368Q1.656 7.68 1.872 7.896Q2.088 8.112 2.4 8.112H13.128Q13.392 8.952 14.076 9.492Q14.76 10.032 15.672 10.032ZM7.224 16.68Q7.224 16.176 7.572 15.84Q7.92 15.504 8.4 15.504Q8.88 15.504 9.216 15.84Q9.552 16.176 9.552 16.68Q9.552 17.16 9.204 17.484Q8.856 17.808 8.4 17.808Q7.92 17.808 7.572 17.472Q7.224 17.136 7.224 16.68ZM8.4 13.992Q7.488 13.992 6.804 14.532Q6.12 15.072 5.856 15.912H2.4Q2.088 15.912 1.872 16.128Q1.656 16.344 1.656 16.656Q1.656 16.968 1.872 17.184Q2.088 17.4 2.4 17.4H5.856Q6.12 18.24 6.804 18.78Q7.488 19.32 8.4 19.32Q9.288 19.32 9.984 18.78Q10.68 18.24 10.92 17.4H21.576Q21.888 17.4 22.104 17.184Q22.32 16.968 22.32 16.656Q22.32 16.344 22.104 16.128Q21.888 15.912 21.576 15.912H10.92Q10.68 15.072 9.984 14.532Q9.288 13.992 8.4 13.992Z"))
    }

    /** 默认事项（HarmonyOS Symbol: sort，U+F0581） */
    val HmSort: ImageVector = materialIcon(name = "HupuIcons.HmSort") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M22.008 4.272Q22.008 3.96 21.792 3.732Q21.576 3.504 21.264 3.504H2.736Q2.424 3.504 2.208 3.732Q1.992 3.96 1.992 4.272Q1.992 4.584 2.208 4.8Q2.424 5.016 2.736 5.016H21.264Q21.576 5.016 21.792 4.8Q22.008 4.584 22.008 4.272ZM15.576 12Q15.576 11.688 15.36 11.472Q15.144 11.256 14.832 11.256H2.736Q2.424 11.256 2.208 11.472Q1.992 11.688 1.992 12Q1.992 12.312 2.208 12.528Q2.424 12.744 2.736 12.744H14.832Q15.144 12.744 15.36 12.528Q15.576 12.312 15.576 12ZM10.128 19.728Q10.128 19.416 9.9 19.2Q9.672 18.984 9.384 18.984H2.736Q2.424 18.984 2.208 19.2Q1.992 19.416 1.992 19.728Q1.992 20.04 2.208 20.256Q2.424 20.472 2.736 20.472H9.384Q9.672 20.472 9.9 20.256Q10.128 20.04 10.128 19.728Z"))
    }

    /** 过滤与屏蔽（HarmonyOS Symbol: funnel，U+F001E） */
    val HmFilter: ImageVector = materialIcon(name = "HupuIcons.HmFilter") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M14.4 21.192V21.096V13.032L21.552 5.28Q21.96 4.824 22.056 4.236Q22.152 3.648 21.912 3.072Q21.672 2.496 21.168 2.172Q20.664 1.848 20.04 1.848H3.96Q3.336 1.848 2.832 2.184Q2.328 2.52 2.088 3.072Q1.848 3.624 1.944 4.224Q2.04 4.824 2.448 5.28L9.576 13.032V18.456Q9.576 18.72 9.684 18.972Q9.792 19.224 9.984 19.392L12.648 21.864Q12.864 22.08 13.2 22.14Q13.536 22.2 13.776 22.056Q14.04 21.96 14.196 21.72Q14.352 21.48 14.4 21.192ZM11.064 12.432 3.552 4.272Q3.408 4.08 3.408 3.864Q3.408 3.648 3.564 3.492Q3.72 3.336 3.96 3.336H20.04Q20.28 3.336 20.424 3.492Q20.568 3.648 20.58 3.876Q20.592 4.104 20.448 4.272L12.912 12.432V20.064L11.088 18.36Z"))
    }

    /** 显示与阅读（HarmonyOS Symbol: sun_max，U+F0050） */
    val HmSun: ImageVector = materialIcon(name = "HupuIcons.HmSun") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M17.496 12Q17.496 13.488 16.752 14.748Q16.008 16.008 14.748 16.752Q13.488 17.496 12 17.496Q10.512 17.496 9.24 16.752Q7.968 16.008 7.236 14.748Q6.504 13.488 6.504 12Q6.504 10.512 7.236 9.252Q7.968 7.992 9.24 7.248Q10.512 6.504 12 6.504Q13.488 6.504 14.748 7.248Q16.008 7.992 16.752 9.252Q17.496 10.512 17.496 12ZM4.992 12Q4.992 13.896 5.94 15.504Q6.888 17.112 8.496 18.06Q10.104 19.008 12 19.008Q13.896 19.008 15.504 18.06Q17.112 17.112 18.06 15.504Q19.008 13.896 19.008 12Q19.008 10.104 18.06 8.496Q17.112 6.888 15.504 5.94Q13.896 4.992 12 4.992Q10.104 4.992 8.496 5.94Q6.888 6.888 5.94 8.496Q4.992 10.104 4.992 12ZM12.744 3.288V2.208Q12.744 1.92 12.528 1.704Q12.312 1.488 12 1.488Q11.688 1.488 11.46 1.704Q11.232 1.92 11.232 2.208V3.288Q11.232 3.576 11.46 3.792Q11.688 4.008 12 4.008Q12.312 4.008 12.528 3.792Q12.744 3.576 12.744 3.288ZM6.36 5.328 5.592 4.56Q5.4 4.344 5.1 4.356Q4.8 4.368 4.584 4.584Q4.344 4.8 4.344 5.1Q4.344 5.4 4.536 5.616L5.304 6.384Q5.496 6.576 5.808 6.576Q6.12 6.576 6.336 6.36Q6.552 6.12 6.564 5.82Q6.576 5.52 6.36 5.328ZM3.288 11.256H2.208Q1.92 11.256 1.716 11.472Q1.512 11.688 1.512 12Q1.512 12.312 1.716 12.54Q1.92 12.768 2.208 12.768H3.288Q3.576 12.768 3.792 12.54Q4.008 12.312 4.008 12Q4.008 11.688 3.792 11.472Q3.576 11.256 3.288 11.256ZM5.328 17.64 4.56 18.384Q4.344 18.6 4.356 18.9Q4.368 19.2 4.584 19.416Q4.8 19.632 5.112 19.644Q5.424 19.656 5.616 19.44L6.384 18.696Q6.576 18.48 6.576 18.18Q6.576 17.88 6.336 17.664Q6.12 17.448 5.82 17.436Q5.52 17.424 5.328 17.64ZM11.256 20.712V21.792Q11.256 22.08 11.472 22.284Q11.688 22.488 12 22.488Q12.312 22.488 12.54 22.284Q12.768 22.08 12.768 21.792V20.712Q12.768 20.424 12.54 20.208Q12.312 19.992 12 19.992Q11.688 19.992 11.472 20.208Q11.256 20.424 11.256 20.712ZM17.616 18.672 18.384 19.44Q18.6 19.656 18.9 19.644Q19.2 19.632 19.416 19.416Q19.632 19.2 19.644 18.888Q19.656 18.576 19.44 18.384L18.696 17.616Q18.48 17.4 18.18 17.412Q17.88 17.424 17.664 17.64Q17.448 17.856 17.436 18.168Q17.424 18.48 17.616 18.672ZM20.712 12.744H21.792Q22.08 12.744 22.296 12.528Q22.512 12.312 22.512 12Q22.512 11.688 22.296 11.46Q22.08 11.232 21.792 11.232H20.712Q20.424 11.232 20.208 11.46Q19.992 11.688 19.992 12Q19.992 12.312 20.208 12.528Q20.424 12.744 20.712 12.744ZM18.672 6.36 19.44 5.616Q19.632 5.4 19.632 5.1Q19.632 4.8 19.416 4.584Q19.2 4.368 18.888 4.356Q18.576 4.344 18.36 4.56L17.616 5.304Q17.424 5.52 17.424 5.82Q17.424 6.12 17.64 6.336Q17.88 6.552 18.18 6.564Q18.48 6.576 18.672 6.36Z"))
    }

    /** 浏览记录（HarmonyOS Symbol: arrow_counterclockwise_clock，U+F03D5） */
    val HmHistory: ImageVector = materialIcon(name = "HupuIcons.HmHistory") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M1.008 12Q1.008 13.008 1.14 13.836Q1.272 14.664 1.584 15.552L1.704 15.864Q1.752 15.984 1.872 16.044Q1.992 16.104 2.124 16.068Q2.256 16.032 2.328 15.912L4.416 12.528Q4.488 12.432 4.464 12.3Q4.44 12.168 4.344 12.084Q4.248 12 4.104 12H2.496Q2.496 9.528 3.696 7.392Q4.896 5.256 6.96 3.948Q9.024 2.64 11.52 2.52Q14.088 2.4 16.332 3.576Q18.576 4.752 19.968 6.864Q21.36 8.976 21.48 11.544Q21.6 14.112 20.424 16.356Q19.248 18.6 17.136 19.992Q15.024 21.384 12.456 21.504Q10.608 21.6 8.88 20.988Q7.152 20.376 5.76 19.176Q5.52 18.984 5.208 18.996Q4.896 19.008 4.704 19.248Q4.536 19.416 4.524 19.668Q4.512 19.92 4.632 20.136Q4.68 20.232 4.776 20.304Q6.432 21.744 8.604 22.428Q10.776 23.112 12.528 22.992Q15.504 22.8 17.964 21.192Q20.424 19.584 21.768 17.016Q23.112 14.448 22.968 11.472Q22.824 8.496 21.228 6.036Q19.632 3.576 17.04 2.22Q14.448 0.864 11.472 1.008Q8.568 1.152 6.168 2.664Q3.768 4.176 2.388 6.648Q1.008 9.12 1.008 12ZM11.232 5.76V11.976Q11.232 12.168 11.28 12.276Q11.328 12.384 11.472 12.528L16.608 17.664Q16.824 17.88 17.136 17.88Q17.448 17.88 17.664 17.664Q17.88 17.448 17.88 17.136Q17.88 16.824 17.664 16.608L12.744 11.688V5.76Q12.744 5.448 12.528 5.232Q12.312 5.016 12 5.016Q11.688 5.016 11.46 5.232Q11.232 5.448 11.232 5.76Z"))
    }

    /** 数据同步（HarmonyOS Symbol: arrow_2_circlepath，U+F00DC） */
    val HmSync: ImageVector = materialIcon(name = "HupuIcons.HmSync") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M7.968 3.408 9.144 4.584Q9.288 4.728 9.492 4.728Q9.696 4.728 9.84 4.584L12.576 1.872Q12.72 1.728 12.72 1.524Q12.72 1.32 12.576 1.164Q12.432 1.008 12.216 1.008Q10.992 0.984 9.864 1.212Q8.736 1.44 7.776 1.848Q3.744 3.528 2.04 7.272Q0.336 11.016 1.392 14.988Q2.448 18.96 5.976 21.216Q6.312 21.384 6.588 21.312Q6.864 21.24 7.008 21Q7.176 20.76 7.128 20.484Q7.08 20.208 6.864 20.016L6.792 19.968Q3.768 17.976 2.856 14.628Q1.944 11.28 3.312 8.1Q4.68 4.92 7.968 3.408ZM18.024 2.76Q17.76 2.592 17.46 2.652Q17.16 2.712 16.968 2.976Q16.8 3.24 16.872 3.552Q16.944 3.864 17.208 4.032Q20.184 5.952 21.12 9.3Q22.056 12.648 20.688 15.852Q19.32 19.056 16.032 20.592L14.856 19.416Q14.688 19.248 14.484 19.248Q14.28 19.248 14.136 19.416L11.424 22.128Q11.28 22.272 11.28 22.476Q11.28 22.68 11.424 22.836Q11.568 22.992 11.784 22.992Q13.056 23.016 14.292 22.728Q15.528 22.44 17.136 21.72Q20.76 19.824 22.2 16.176Q23.64 12.528 22.536 8.748Q21.432 4.968 18.024 2.76Z"))
    }

    /** 关于（HarmonyOS Symbol: info_circle，U+F0296） */
    val HmInfo: ImageVector = materialIcon(name = "HupuIcons.HmInfo") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M22.992 12Q22.992 9.024 21.516 6.492Q20.04 3.96 17.508 2.484Q14.976 1.008 12 1.008Q9.024 1.008 6.492 2.496Q3.96 3.984 2.484 6.504Q1.008 9.024 1.008 12Q1.008 14.976 2.484 17.496Q3.96 20.016 6.492 21.504Q9.024 22.992 12 22.992Q14.976 22.992 17.508 21.516Q20.04 20.04 21.516 17.508Q22.992 14.976 22.992 12ZM12 2.496Q14.568 2.496 16.752 3.78Q18.936 5.064 20.22 7.248Q21.504 9.432 21.504 12Q21.504 14.568 20.22 16.752Q18.936 18.936 16.752 20.22Q14.568 21.504 12 21.504Q9.408 21.504 7.224 20.22Q5.04 18.936 3.768 16.752Q2.496 14.568 2.496 12Q2.496 9.432 3.768 7.248Q5.04 5.064 7.224 3.78Q9.408 2.496 12 2.496ZM12 8.28Q12.528 8.28 12.888 7.908Q13.248 7.536 13.248 7.032Q13.248 6.504 12.888 6.132Q12.528 5.76 12 5.76Q11.472 5.76 11.112 6.132Q10.752 6.504 10.752 7.032Q10.752 7.536 11.112 7.908Q11.472 8.28 12 8.28ZM12 18.216Q12.408 18.216 12.708 17.916Q13.008 17.616 13.008 17.208V10.464Q13.008 10.056 12.708 9.768Q12.408 9.48 12 9.48Q11.592 9.48 11.292 9.768Q10.992 10.056 10.992 10.464V17.208Q10.992 17.616 11.292 17.916Q11.592 18.216 12 18.216Z"))
    }

    /** 退出登录（HarmonyOS Symbol: power，U+F0036） */
    val HmPower: ImageVector = materialIcon(name = "HupuIcons.HmPower") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M12.744 11.208V2.784Q12.744 2.472 12.528 2.256Q12.312 2.04 12 2.04Q11.688 2.04 11.472 2.256Q11.256 2.472 11.256 2.784V11.208Q11.256 11.52 11.472 11.736Q11.688 11.952 12 11.952Q12.312 11.952 12.528 11.736Q12.744 11.52 12.744 11.208ZM21.96 12Q21.96 9.288 20.58 6.96Q19.2 4.632 16.824 3.288Q16.56 3.144 16.26 3.228Q15.96 3.312 15.816 3.576Q15.648 3.84 15.744 4.152Q15.84 4.464 16.104 4.608Q18.12 5.712 19.284 7.704Q20.448 9.696 20.448 12Q20.448 14.28 19.308 16.224Q18.168 18.168 16.224 19.308Q14.28 20.448 12 20.448Q9.72 20.448 7.776 19.308Q5.832 18.168 4.692 16.224Q3.552 14.28 3.552 12Q3.552 9.696 4.716 7.704Q5.88 5.712 7.896 4.608Q8.16 4.44 8.256 4.14Q8.352 3.84 8.184 3.576Q8.04 3.312 7.74 3.228Q7.44 3.144 7.176 3.288Q4.8 4.608 3.42 6.948Q2.04 9.288 2.04 12Q2.04 14.712 3.384 16.992Q4.728 19.272 7.008 20.604Q9.288 21.936 12 21.936Q14.712 21.936 16.992 20.604Q19.272 19.272 20.616 16.992Q21.96 14.712 21.96 12Z"))
    }

    // -------------------------------------------------------------------------
    // 1.387：自定义事项 / 帖子详情底部操作条图标 —— HarmonyOS Symbol（2.3，wght 400）
    // -------------------------------------------------------------------------

    /** 自定义事项·热帖来源版块（HarmonyOS Symbol: puzzle，U+F04A0） */
    val HmPuzzle: ImageVector = materialIcon(name = "HupuIcons.HmPuzzle") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M2.016 5.952V18.048Q2.016 19.104 2.544 20.016Q3.072 20.928 3.972 21.456Q4.872 21.984 5.952 21.984H18.048Q19.128 21.984 20.04 21.456Q20.952 20.928 21.48 20.016Q22.008 19.104 22.008 18.048V5.952Q22.008 4.872 21.48 3.96Q20.952 3.048 20.04 2.52Q19.128 1.992 18.048 1.992H5.952Q4.872 1.992 3.972 2.52Q3.072 3.048 2.544 3.96Q2.016 4.872 2.016 5.952ZM20.52 13.992H15.504V3.504H18.048Q18.72 3.504 19.284 3.84Q19.848 4.176 20.184 4.728Q20.52 5.28 20.52 5.952ZM14.016 10.008V13.992H10.008V10.008ZM14.016 3.504V8.496H3.504V5.952Q3.504 5.28 3.84 4.728Q4.176 4.176 4.728 3.84Q5.28 3.504 5.952 3.504ZM3.504 10.008H8.52V20.496H5.952Q5.28 20.496 4.728 20.16Q4.176 19.824 3.84 19.272Q3.504 18.72 3.504 18.048ZM10.008 20.496V15.48H20.52V18.048Q20.52 18.72 20.184 19.272Q19.848 19.824 19.284 20.16Q18.72 20.496 18.048 20.496Z"))
    }

    /** 帖子详情底栏·评论（HarmonyOS Symbol: ellipsis_bubble，U+F0473） */
    val HmCommentBubble: ImageVector = materialIcon(name = "HupuIcons.HmCommentBubble") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M6.096 11.592Q6.096 12 6.384 12.3Q6.672 12.6 7.08 12.6Q7.488 12.6 7.788 12.3Q8.088 12 8.088 11.592Q8.088 11.184 7.788 10.896Q7.488 10.608 7.08 10.608Q6.672 10.608 6.384 10.896Q6.096 11.184 6.096 11.592ZM8.64 20.52 8.784 20.448Q9.36 20.112 9.528 20.112Q10.704 20.352 12 20.352Q14.76 20.352 17.088 19.14Q19.416 17.928 20.784 15.864Q22.152 13.8 22.152 11.352Q22.152 8.904 20.784 6.828Q19.416 4.752 17.088 3.54Q14.76 2.328 12 2.328Q9.24 2.328 6.912 3.54Q4.584 4.752 3.216 6.828Q1.848 8.904 1.848 11.352Q1.848 13.248 2.712 15Q3.576 16.752 5.16 18.024Q5.472 18.264 5.304 18.888Q5.136 19.512 4.728 20.472L4.656 20.64Q4.56 20.832 4.584 21.036Q4.608 21.24 4.752 21.408Q5.04 21.72 5.472 21.648Q6.456 21.48 7.14 21.204Q7.824 20.928 8.64 20.52ZM20.64 11.352Q20.64 13.392 19.476 15.12Q18.312 16.848 16.332 17.856Q14.352 18.864 12 18.864Q10.92 18.864 9.864 18.648Q9.504 18.552 9.144 18.66Q8.784 18.768 8.208 19.056Q8.16 19.08 8.148 19.092Q8.136 19.104 8.088 19.128Q7.488 19.44 6.6 19.8L6.648 19.632Q6.888 18.768 6.804 18.048Q6.72 17.328 6.096 16.848Q4.776 15.792 4.056 14.352Q3.336 12.912 3.336 11.352Q3.336 9.312 4.5 7.584Q5.664 5.856 7.656 4.836Q9.648 3.816 12 3.816Q14.352 3.816 16.332 4.836Q18.312 5.856 19.476 7.584Q20.64 9.312 20.64 11.352ZM12 13.248Q12.696 13.248 13.176 12.756Q13.656 12.264 13.656 11.592Q13.656 10.92 13.176 10.44Q12.696 9.96 12 9.96Q11.304 9.96 10.824 10.44Q10.344 10.92 10.344 11.592Q10.344 12.264 10.836 12.756Q11.328 13.248 12 13.248ZM16.92 12.6Q17.328 12.6 17.616 12.3Q17.904 12 17.904 11.592Q17.904 11.184 17.616 10.896Q17.328 10.608 16.92 10.608Q16.512 10.608 16.212 10.896Q15.912 11.184 15.912 11.592Q15.912 12 16.212 12.3Q16.512 12.6 16.92 12.6Z"))
    }

    /** 帖子详情底栏·推荐（未推荐）（HarmonyOS Symbol: hand_thumbsup，U+F05D8） */
    val HmThumbsUp: ImageVector = materialIcon(name = "HupuIcons.HmThumbsUp") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M19.272 9.48H19.08L15.504 9.504L16.656 5.04Q16.896 4.08 16.68 3.408Q16.464 2.736 15.6 2.256Q14.88 1.872 14.088 2.016Q13.296 2.16 12.84 2.76L7.488 9.96H4.056Q3.216 9.96 2.508 10.368Q1.8 10.776 1.392 11.484Q0.984 12.192 0.984 13.032V18.888Q0.984 19.728 1.404 20.436Q1.824 21.144 2.532 21.564Q3.24 21.984 4.08 21.984H17.424Q18.744 21.984 19.824 21.18Q20.904 20.376 21.264 19.104L22.872 13.464Q23.088 12.696 22.932 11.94Q22.776 11.184 22.296 10.584Q21.696 9.84 21 9.66Q20.304 9.48 19.272 9.48ZM4.056 11.472H6.744V20.496H4.08Q3.408 20.496 2.94 20.04Q2.472 19.584 2.472 18.912V13.056Q2.472 12.408 2.94 11.94Q3.408 11.472 4.056 11.472ZM17.424 20.496H8.232V11.472L13.968 3.792Q14.16 3.552 14.412 3.516Q14.664 3.48 14.88 3.6Q15.24 3.792 15.288 4.032Q15.336 4.272 15.192 4.776L14.04 9.096Q13.872 9.72 14.04 10.164Q14.208 10.608 14.652 10.836Q15.096 11.064 15.768 11.04L19.104 10.992H19.392Q20.04 10.968 20.424 11.088Q20.808 11.208 21.12 11.568Q21.384 11.88 21.468 12.276Q21.552 12.672 21.432 13.08L19.824 18.696Q19.584 19.512 18.924 20.004Q18.264 20.496 17.424 20.496ZM3.984 17.28V18.768Q3.984 19.08 4.2 19.296Q4.416 19.512 4.728 19.512Q5.04 19.512 5.256 19.296Q5.472 19.08 5.472 18.768V17.28Q5.472 16.968 5.256 16.752Q5.04 16.536 4.728 16.536Q4.416 16.536 4.2 16.752Q3.984 16.968 3.984 17.28Z"))
    }

    /** 帖子详情底栏·推荐（已推荐）（HarmonyOS Symbol: hand_thumbsup_fill，U+F05D7） */
    val HmThumbsUpFill: ImageVector = materialIcon(name = "HupuIcons.HmThumbsUpFill") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M1.008 12.912V18.96Q1.008 19.776 1.416 20.46Q1.824 21.144 2.508 21.552Q3.192 21.96 4.008 21.96H6.528Q6.744 21.96 6.888 21.816Q7.032 21.672 7.032 21.48V10.416Q7.032 10.224 6.888 10.068Q6.744 9.912 6.528 9.912H4.008Q3.192 9.912 2.508 10.32Q1.824 10.728 1.416 11.412Q1.008 12.096 1.008 12.912ZM4.272 16.44Q4.584 16.44 4.812 16.656Q5.04 16.872 5.04 17.184V18.648Q5.04 18.96 4.812 19.188Q4.584 19.416 4.272 19.416Q3.96 19.416 3.744 19.188Q3.528 18.96 3.528 18.648V17.184Q3.528 16.872 3.744 16.656Q3.96 16.44 4.272 16.44ZM8.376 21.984H17.424Q18.768 21.984 19.836 21.18Q20.904 20.376 21.264 19.104L22.872 13.488Q23.088 12.72 22.932 11.952Q22.776 11.184 22.296 10.584Q21.696 9.84 21 9.66Q20.304 9.48 19.272 9.48H19.056L15.504 9.504Q16.584 5.4 16.68 5.04Q16.872 4.032 16.656 3.372Q16.44 2.712 15.624 2.28Q14.904 1.872 14.112 2.028Q13.32 2.184 12.864 2.784L8.136 9.168V21.744Q8.136 21.84 8.208 21.912Q8.28 21.984 8.376 21.984Z"))
    }

    /** 帖子详情底栏·分享（HarmonyOS Symbol: arrowshape_turn_up_right，U+F0910） */
    val HmShareArrow: ImageVector = materialIcon(name = "HupuIcons.HmShareArrow") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M1.56 21.024Q1.824 21.096 2.076 20.988Q2.328 20.88 2.472 20.64Q3.336 18.864 4.764 17.568Q6.192 16.272 8.004 15.576Q9.816 14.88 11.784 14.88H11.952V18.432Q11.952 18.96 12.228 19.38Q12.504 19.8 12.984 20.04Q13.464 20.232 13.956 20.148Q14.448 20.064 14.856 19.728L22.32 13.032Q22.632 12.72 22.812 12.324Q22.992 11.928 22.992 11.496Q22.992 11.064 22.812 10.668Q22.632 10.272 22.32 9.984L14.88 3.24Q14.496 2.88 13.992 2.808Q13.488 2.736 13.008 2.952Q12.528 3.168 12.24 3.6Q11.952 4.032 11.952 4.56V8.424Q8.856 8.904 6.384 10.572Q3.912 12.24 2.484 14.784Q1.056 17.328 0.984 20.28Q0.984 20.544 1.14 20.748Q1.296 20.952 1.56 21.024ZM13.464 4.464Q13.488 4.344 13.632 4.308Q13.776 4.272 13.872 4.368L21.312 11.088Q21.504 11.256 21.504 11.496Q21.504 11.736 21.312 11.904L13.872 18.624Q13.8 18.696 13.692 18.696Q13.584 18.696 13.512 18.624Q13.44 18.552 13.44 18.432V13.464L12.744 13.416Q9.936 13.224 7.38 14.22Q4.824 15.216 3.024 17.208Q3.72 15.12 5.232 13.524Q6.744 11.928 8.712 10.98Q10.68 10.032 12.768 9.816L13.44 9.744V4.56Q13.44 4.488 13.464 4.464Z"))
    }

    /** 帮助 / 说明（HarmonyOS Symbol: questionmark_circle 去圆框，问号放大 1.5 倍，U+F0100） */
    val HmHelp: ImageVector = materialIcon(name = "HupuIcons.HmHelp") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M13.152 15.312V14.412Q13.152 13.944 13.422 13.566Q13.692 13.188 14.196 12.972Q15.852 12.216 16.68 10.614Q17.508 9.012 17.184 7.212Q16.932 5.628 15.726 4.44Q14.52 3.252 12.936 2.964Q11.748 2.784 10.614 3.072Q9.48 3.36 8.58 4.116Q7.68 4.872 7.194 5.934Q6.708 6.996 6.708 8.148Q6.708 8.616 7.05 8.958Q7.392 9.3 7.86 9.3Q8.328 9.3 8.652 8.958Q8.976 8.616 8.976 8.148Q8.976 7.5 9.264 6.888Q9.552 6.276 10.056 5.844Q10.56 5.412 11.208 5.25Q11.856 5.088 12.54 5.196Q13.476 5.376 14.142 6.042Q14.808 6.708 14.952 7.608Q15.132 8.652 14.664 9.552Q14.196 10.452 13.26 10.92Q12.144 11.388 11.514 12.324Q10.884 13.26 10.884 14.412V15.312Q10.884 15.78 11.208 16.104Q11.532 16.428 12 16.428Q12.468 16.428 12.81 16.104Q13.152 15.78 13.152 15.312ZM12 20.964Q12.612 20.964 13.062 20.532Q13.512 20.1 13.512 19.452Q13.512 18.84 13.062 18.408Q12.612 17.976 12 17.976Q11.388 17.976 10.938 18.408Q10.488 18.84 10.488 19.452Q10.488 20.1 10.938 20.532Q11.388 20.964 12 20.964Z"))
    }

    /** 过滤与屏蔽（我的页）（HarmonyOS Symbol: eye_slash，U+F011F） */
    val HmEyeSlash: ImageVector = materialIcon(name = "HupuIcons.HmEyeSlash") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M20.712 20.688Q20.928 20.472 20.928 20.16Q20.928 19.848 20.712 19.632L4.32 3.24Q4.08 3.024 3.768 3.024Q3.456 3.024 3.264 3.24Q3.024 3.456 3 3.732Q2.976 4.008 3.192 4.224L19.632 20.688Q19.896 20.904 20.184 20.904Q20.472 20.904 20.712 20.688ZM13.92 17.352Q12.048 17.76 10.152 17.328Q7.848 16.8 5.868 15.408Q3.888 14.016 2.664 12V11.832Q3.816 9.888 5.712 8.544L4.632 7.488Q2.448 9.072 1.128 11.472Q1.008 11.688 1.008 11.94Q1.008 12.192 1.128 12.432Q2.232 14.4 3.96 15.888Q5.688 17.376 7.776 18.18Q9.864 18.984 12 18.984Q13.848 18.984 15.6 18.408L14.424 17.232Q14.184 17.28 13.92 17.352ZM7.584 10.968Q7.392 10.68 7.224 10.68Q7.056 10.68 6.96 10.992Q6.768 11.712 6.768 12.408Q6.768 13.824 7.464 15.024Q8.16 16.224 9.36 16.92Q10.56 17.616 11.976 17.616Q13.2 17.616 14.208 17.112L9.12 11.952Q8.64 11.904 8.244 11.64Q7.848 11.376 7.584 10.968ZM17.16 12.408Q17.16 10.992 16.464 9.804Q15.768 8.616 14.58 7.92Q13.392 7.224 11.976 7.224Q11.112 7.224 10.392 7.464L16.92 13.992Q17.16 13.152 17.16 12.408ZM22.872 12.432Q22.992 12.192 22.992 11.94Q22.992 11.688 22.872 11.472Q21.768 9.48 20.04 8.016Q18.312 6.552 16.236 5.772Q14.16 4.992 12 4.992Q10.248 4.992 8.472 5.544L9.696 6.768Q10.872 6.504 12 6.504Q14.856 6.504 17.376 7.956Q19.896 9.408 21.36 11.856V12.048Q20.208 13.968 18.288 15.36L19.368 16.44Q21.528 14.832 22.872 12.432Z"))
    }

    /** 发帖（我的页顶栏）（HarmonyOS Symbol: paintbrush，U+F07DE） */
    val HmPaintbrush: ImageVector = materialIcon(name = "HupuIcons.HmPaintbrush") {
        addPath(fill = SolidColor(Color.Black), pathData = addPathNodes("M9.024 19.776Q9.744 18.936 9.936 17.82Q10.128 16.704 9.48 15.768Q9.048 15.12 8.364 14.772Q7.68 14.424 6.888 14.46Q6.096 14.496 5.376 14.976Q4.944 15.312 4.692 15.708Q4.44 16.104 4.296 16.68Q3.984 17.76 2.592 18.864Q2.424 19.008 2.364 19.236Q2.304 19.464 2.388 19.692Q2.472 19.92 2.736 20.088Q4.512 21.144 5.904 21.144Q6.792 21.144 7.62 20.784Q8.448 20.424 9.024 19.776ZM5.688 17.232Q6.048 15.72 7.296 15.984Q7.896 16.128 8.208 16.608Q8.52 17.088 8.448 17.688Q8.376 18.288 7.896 18.792Q7.44 19.296 6.756 19.512Q6.072 19.728 5.376 19.584Q4.848 19.488 4.32 19.2Q4.872 18.792 5.184 18.372Q5.496 17.952 5.688 17.232ZM12.816 15.432Q13.776 14.616 15.276 13.152Q16.776 11.688 18.096 10.176Q20.568 7.392 21.336 5.592Q21.744 4.608 21.6 3.9Q21.456 3.192 20.808 2.952Q20.16 2.712 19.152 3.096Q17.784 3.624 16.212 4.848Q14.64 6.072 13.56 7.056Q12.744 7.824 11.292 9.36Q9.84 10.896 9.12 11.688Q8.736 12.12 8.748 12.696Q8.76 13.272 9.168 13.68L10.848 15.36Q11.232 15.744 11.784 15.792Q12.336 15.84 12.816 15.432ZM14.568 8.16Q15.144 7.608 15.72 7.152Q16.704 6.312 17.592 5.7Q18.48 5.088 19.176 4.728Q19.776 4.416 19.992 4.38Q20.208 4.344 20.148 4.56Q20.088 4.776 19.752 5.4Q18.936 6.984 16.968 9.192Q15.648 10.68 14.196 12.132Q12.744 13.584 11.904 14.304L10.248 12.696Q11.376 11.472 12.624 10.14Q13.872 8.808 14.568 8.16Z"))
    }
}