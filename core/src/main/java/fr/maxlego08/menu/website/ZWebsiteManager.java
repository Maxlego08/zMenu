package fr.maxlego08.menu.website;

import fr.maxlego08.menu.api.text.Placeholders;

import fr.maxlego08.menu.zcore.logger.Logger;

import com.google.gson.JsonObject;
import fr.maxlego08.menu.ZMenuPlugin;
import fr.maxlego08.menu.api.configuration.Configuration;
import fr.maxlego08.menu.common.utils.Message;
import fr.maxlego08.menu.api.website.DisallowedHostException;
import fr.maxlego08.menu.api.website.DownloadResult;
import fr.maxlego08.menu.api.website.WebsiteManager;
import fr.maxlego08.menu.common.utils.ZUtils;
import fr.maxlego08.menu.website.request.HttpRequest;
import fr.maxlego08.menu.website.sync.LiveSyncManager;
import org.bukkit.command.CommandSender;
import org.jspecify.annotations.NonNull;

import java.io.File;
import java.io.IOException;
import java.net.*;
import java.nio.file.Paths;
import java.util.Locale;

public class ZWebsiteManager extends ZUtils implements WebsiteManager {

    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 30_000;

    private final String API_URL;

    private final ZMenuPlugin plugin;
    private final LiveSyncManager liveSyncManager;

    public ZWebsiteManager(ZMenuPlugin plugin) {
        super();
        this.plugin = plugin;
        this.API_URL = plugin.getConfig().getString("api-url", "https://minecraft-inventory-builder.com/api/v2/");
        this.liveSyncManager = new LiveSyncManager(plugin, this.API_URL);
    }

    /**
     * @return the live-sync manager (WebSocket link + push-to-reload pipeline).
     */
    public LiveSyncManager getLiveSyncManager() {
        return this.liveSyncManager;
    }

    @Override
    public void onEnable() {
        this.liveSyncManager.onEnable();
    }

    @Override
    public void onDisable() {
        this.liveSyncManager.onDisable();
    }

    @Override
    public boolean isLinked() {
        return this.liveSyncManager.isLinked();
    }

    @Override
    public void startDeviceFlow(CommandSender sender) {
        this.liveSyncManager.startDeviceFlow(sender);
    }

    @Override
    public void connect(CommandSender sender) {
        this.liveSyncManager.connect(sender);
    }

    @Override
    public void forceUnlink(CommandSender sender) {
        this.liveSyncManager.forceUnlink(sender);
    }

    @Override
    public String getApiUrl() {
        return this.API_URL;
    }

    private String getHostFromUrl(String urlString) {
        try {
            return new URI(urlString).toURL().getHost();
        } catch (MalformedURLException | URISyntaxException e) {
            return null;
        }
    }

    @Override
    public void downloadFromUrl(@NonNull CommandSender sender, @NonNull String baseUrl, boolean force) {

        message(sender, Message.WEBSITE_DOWNLOAD_START);
        this.plugin.getScheduler().runAsync(w -> {
            DownloadResult result = this.performDownload(baseUrl, force, sender);
            switch (result) {
                case SUCCESS -> {
                }
                case ERROR_HOST_NOT_ALLOWED -> {
                    String host = this.getHostFromUrl(baseUrl);
                    message(sender, Message.WEBSITE_DOWNLOAD_ERROR_HOST, Placeholders.raw("host", host != null ? host : "<invalid>").withRaw("allowed", String.join(", ", Configuration.allowedDownloadableWebsite)));
                }
                case ERROR_IO -> message(sender, Message.WEBSITE_DOWNLOAD_ERROR_CONSOLE);
                case ERROR_INVALID_FILE_TYPE -> message(sender, Message.WEBSITE_DOWNLOAD_ERROR_TYPE);
                case ERROR_FILE_ALREADY_EXISTS -> message(sender, Message.WEBSITE_INVENTORY_EXIST);
            }
        });
    }

    private DownloadResult performDownload(String baseUrl, boolean force, CommandSender sender) {
        try {
            String finalUrl = this.followRedirection(baseUrl);

            String fileName;
            URL url = new URI(finalUrl).toURL();
            HttpURLConnection httpURLConnection = (HttpURLConnection) url.openConnection();
            httpURLConnection.setInstanceFollowRedirects(false);
            httpURLConnection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            httpURLConnection.setReadTimeout(READ_TIMEOUT_MS);
            try {
                if (!this.isYmlFile(httpURLConnection)) {
                    return DownloadResult.ERROR_INVALID_FILE_TYPE;
                }

                fileName = this.getFileNameFromContentDisposition(httpURLConnection);
            } finally {
                httpURLConnection.disconnect();
            }

            File folder = new File(this.plugin.getDataFolder(), "inventories/downloads");
            if (!folder.exists()) folder.mkdirs();
            File file = new File(folder, fileName);

            if (file.exists() && !force) {
                return DownloadResult.ERROR_FILE_ALREADY_EXISTS;
            }

            final String finalFileName = fileName;
            HttpRequest request = new HttpRequest(finalUrl, new JsonObject());
            request.setMethod("GET");
            request.setFollowRedirects(false);
            request.submitForFileDownload(this.plugin, file, isSuccess -> message(sender, isSuccess ? Message.WEBSITE_INVENTORY_SUCCESS : Message.WEBSITE_INVENTORY_ERROR, Placeholders.raw("name", finalFileName)));

            return DownloadResult.SUCCESS;
        } catch (DisallowedHostException exception) {
            Logger.error(exception);
            return DownloadResult.ERROR_HOST_NOT_ALLOWED;
        } catch (IOException | URISyntaxException exception) {
            Logger.error(exception);
            return DownloadResult.ERROR_IO;
        }
    }

    private boolean isValidHost(String urlString) throws IOException {
        String host = this.getHostFromUrl(urlString);
        if (host == null || host.isBlank()) {
            return false;
        }
        final String lowerCaseHost = host.toLowerCase(Locale.ROOT);
        return Configuration.allowedDownloadableWebsite.stream().map(String::toLowerCase).anyMatch(lowerCaseHost::equals);
    }

    private String followRedirection(String urlString) throws IOException, URISyntaxException {
        return this.resolveRedirectChain(urlString, 0);
    }

    private String resolveRedirectChain(String urlString, int hopCount) throws IOException, URISyntaxException {
        if (hopCount > 10) {
            throw new IOException("Too many redirects (>10 hops)");
        }

        if (!this.isValidHost(urlString)) {
            throw new DisallowedHostException("Disallowed host in redirect chain");
        }

        URI uri = new URI(urlString);
        HttpURLConnection conn = (HttpURLConnection) uri.toURL().openConnection();
        String location;
        try {
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            int status = conn.getResponseCode();
            if (status < 300 || status >= 400 || status == HttpURLConnection.HTTP_NOT_MODIFIED) return urlString;
            location = conn.getHeaderField("Location");
        } finally {
            conn.disconnect();
        }

        if (location == null || location.isBlank()) {
            throw new IOException("Redirect has no Location header");
        }
        return this.resolveRedirectChain(uri.resolve(location).toString(), hopCount + 1);
    }

    private boolean isYmlFile(HttpURLConnection connection) throws IOException {
        String contentType = connection.getContentType();
        return contentType != null && (contentType.contains("text/yaml") || contentType.contains("application/x-yaml"));
    }

    private String getFileNameFromContentDisposition(HttpURLConnection conn) {
        String contentDisposition = conn.getHeaderField("Content-Disposition");
        String fileName = null;

        if (contentDisposition != null) {
            int index = contentDisposition.indexOf("filename=");
            if (index > 0) {
                fileName = contentDisposition.substring(index + 9).replaceAll("\"", "").trim();
            }
        }

        if (fileName != null && !fileName.isBlank()) {
            fileName = Paths.get(fileName).getFileName().toString();
            if (fileName.matches("[a-zA-Z0-9_\\-]{1,64}\\.yml")) {
                return fileName;
            }
        }

        return this.generateRandomString(16) + ".yml";
    }
}