package com.lab5.ex2;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.loader.content.AsyncTaskLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;

final class UrlContentLoader extends AsyncTaskLoader<LoaderResult> {

    static final String ARG_URL = "arg_url";
    private static final int MAX_PREVIEW_LENGTH = 500;
    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 10_000;

    private final String urlText;
    private LoaderResult cachedResult;

    UrlContentLoader(@NonNull Context context, @NonNull String urlText) {
        super(context);
        this.urlText = urlText;
    }

    @Override
    protected void onStartLoading() {
        if (cachedResult != null) {
            deliverResult(cachedResult);
        }

        if (takeContentChanged() || cachedResult == null) {
            forceLoad();
        }
    }

    @Override
    public LoaderResult loadInBackground() {
        if (urlText.trim().isEmpty()) {
            return LoaderResult.error(getContext().getString(R.string.error_empty_url));
        }

        HttpURLConnection connection = null;
        BufferedReader reader = null;

        try {
            URL url = new URL(urlText);
            String protocol = url.getProtocol();
            if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
                return LoaderResult.error(getContext().getString(R.string.error_invalid_url));
            }

            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.connect();

            int responseCode = connection.getResponseCode();
            if (responseCode < HttpURLConnection.HTTP_OK
                    || responseCode >= HttpURLConnection.HTTP_MULT_CHOICE) {
                return LoaderResult.error(
                        getContext().getString(R.string.error_http_status, responseCode)
                );
            }

            reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)
            );

            String preview = readPreview(reader);
            if (preview.isEmpty()) {
                return LoaderResult.error(getContext().getString(R.string.error_empty_response));
            }

            return LoaderResult.success(preview);
        } catch (MalformedURLException exception) {
            return LoaderResult.error(getContext().getString(R.string.error_invalid_url));
        } catch (IOException exception) {
            String detail = exception.getMessage();
            if (detail == null || detail.trim().isEmpty()) {
                detail = getContext().getString(R.string.error_unknown);
            }
            return LoaderResult.error(getContext().getString(R.string.error_network, detail));
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                    // Nothing else to do during cleanup.
                }
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private String readPreview(BufferedReader reader) throws IOException {
        char[] buffer = new char[256];
        StringBuilder builder = new StringBuilder(MAX_PREVIEW_LENGTH);
        int charsRead;

        while ((charsRead = reader.read(buffer)) != -1 && builder.length() < MAX_PREVIEW_LENGTH) {
            int charsToAppend = Math.min(charsRead, MAX_PREVIEW_LENGTH - builder.length());
            builder.append(buffer, 0, charsToAppend);
        }

        return builder.toString();
    }

    @Override
    public void deliverResult(LoaderResult data) {
        cachedResult = data;
        if (isReset()) {
            return;
        }
        super.deliverResult(data);
    }

    @Override
    protected void onStopLoading() {
        cancelLoad();
    }

    @Override
    protected void onReset() {
        super.onReset();
        onStopLoading();
        cachedResult = null;
    }
}
