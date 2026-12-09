package fr.maxlego08.menu.api.website;

/**
 * The outcome of downloading a file.
 */
public enum DownloadResult {
    /**
     * The file was downloaded.
     */
    SUCCESS,
    /**
     * The host of the URL is not allowed.
     */
    ERROR_HOST_NOT_ALLOWED,
    /**
     * The file is not of an accepted type.
     */
    ERROR_INVALID_FILE_TYPE,
    /**
     * A file of that name already exists.
     */
    ERROR_FILE_ALREADY_EXISTS,
    /**
     * Reading or writing the file failed.
     */
    ERROR_IO
}