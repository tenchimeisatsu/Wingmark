package com.wingmark.app.update

sealed class AppUpdateException(
    message: String,
) : Exception(message) {
    data object NoNetwork : AppUpdateException("Нет интернета")

    data object ReleasesUnavailable : AppUpdateException("Релизы недоступны")

    data object NoPublishedRelease : AppUpdateException("Нет опубликованного релиза")

    data object ApkMissing : AppUpdateException("В релизе нет APK")

    data object UntrustedDownload : AppUpdateException("Ссылка на файл не с GitHub")

    data object IntegrityFailed : AppUpdateException("Файл скачался с ошибкой")

    data object UntrustedApk : AppUpdateException("Файл не похож на обновление Wingmark")

    data class DownloadFailed(
        val detail: String,
    ) : AppUpdateException(detail)
}
