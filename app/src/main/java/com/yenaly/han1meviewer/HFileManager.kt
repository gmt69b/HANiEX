package com.yenaly.han1meviewer
import android.content.Context
import android.os.Environment
import com.yenaly.han1meviewer.util.DownloadFileNames
import java.io.File

object HFileManager {

    const val HANIME_DOWNLOAD_FOLDER = "hanime_download"
    const val DEF_VIDEO_TYPE = DownloadFileNames.DEFAULT_VIDEO_EXTENSION
    const val DEF_VIDEO_COVER_TYPE = DownloadFileNames.DEFAULT_COVER_EXTENSION
    val illegalCharsRegex = Regex("""["*/:<>?\\|\x00-\x1F\x7F]""")

    fun getAppDownloadFolder(context: Context): File {
        return if (Preferences.isUsePrivateStorage) {
            File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), APP_NAME
            )
        } else {
            File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                APP_NAME
            )
        }
    }

    fun getDownloadVideoFolder(context: Context, videoCode: String): File {

        val relative = com.yenaly.han1meviewer.util.DownloadLayout.segmentsFor(videoCode)
            .joinToString("/")
        return File(getAppDownloadFolder(context), relative)
    }

    /**
     * Video file of a download. The name is built from videoCode / quality only (see [DownloadFileNames]),
     * so a very long title can never exceed the file system's file name limit.
     */
    fun getDownloadVideoFile(
        context: Context,
        videoCode: String,
        quality: String,
        suffix: String = DEF_VIDEO_TYPE
    ): File {
        return File(
            getDownloadVideoFolder(context, videoCode),
            createVideoName(videoCode, quality, suffix)
        )
    }

    /** Cover file; all qualities of one video share one fixed-name cover. */
    fun getDownloadVideoCoverFile(
        context: Context,
        videoCode: String,
        suffix: String = DEF_VIDEO_COVER_TYPE
    ): File {
        return File(
            getDownloadVideoFolder(context, videoCode),
            createVideoCoverName(suffix)
        )
    }

    fun createVideoName(videoCode: String, quality: String, suffix: String): String =
        DownloadFileNames.videoName(videoCode, quality, suffix)

    fun createVideoCoverName(suffix: String): String =
        DownloadFileNames.coverName(suffix)

    @Deprecated("下载工具已经创建了nomedia，没必要重复创建")
    private fun File.makeFolderNoMedia() {
        if (!exists() && !mkdirs()) {
            android.util.Log.w("HFileManager", "⚠️ 目录创建失败: $absolutePath")
            return
        }

        if (!isDirectory) {
            android.util.Log.w("HFileManager", "⚠️ 已存在但不是文件夹: $absolutePath")
            return
        }

        val noMedia = File(this, ".nomedia")
        if (!noMedia.exists()) {
            runCatching { noMedia.createNewFile() }
                .onFailure { android.util.Log.w("HFileManager", "⚠️ 创建 .nomedia 失败: ${it.message}") }
        }
    }
}
