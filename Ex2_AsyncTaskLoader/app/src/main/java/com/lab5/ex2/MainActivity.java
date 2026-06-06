package com.lab5.ex2;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.Loader;

import java.net.MalformedURLException;
import java.net.URL;

public class MainActivity extends AppCompatActivity implements LoaderManager.LoaderCallbacks<LoaderResult> {

    private static final int URL_LOADER_ID = 100;
    private static final String STATE_IS_LOADING = "state_is_loading";
    private static final String STATE_LAST_URL = "state_last_url";

    private EditText urlInputEditText;
    private Button loadDataButton;
    private ProgressBar loadingProgressBar;
    private TextView resultTextView;
    private boolean isLoading;
    private String lastRequestedUrl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        urlInputEditText = findViewById(R.id.editTextUrl);
        loadDataButton = findViewById(R.id.buttonLoadData);
        loadingProgressBar = findViewById(R.id.progressBarLoading);
        resultTextView = findViewById(R.id.textViewResult);

        loadDataButton.setOnClickListener(view -> loadData());

        lastRequestedUrl = urlInputEditText.getText().toString().trim();
        if (savedInstanceState != null) {
            isLoading = savedInstanceState.getBoolean(STATE_IS_LOADING, false);
            lastRequestedUrl = savedInstanceState.getString(STATE_LAST_URL, lastRequestedUrl);
        }

        LoaderManager loaderManager = LoaderManager.getInstance(this);
        Loader<LoaderResult> existingLoader = loaderManager.getLoader(URL_LOADER_ID);
        if (existingLoader != null) {
            setLoadingUi(isLoading);
            loaderManager.initLoader(URL_LOADER_ID, null, this);
        } else if (isLoading && isValidHttpUrl(lastRequestedUrl)) {
            urlInputEditText.setText(lastRequestedUrl);
            showLoadingState();
            restartUrlLoader(lastRequestedUrl);
        } else {
            showIdleState();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_IS_LOADING, isLoading);
        outState.putString(STATE_LAST_URL, lastRequestedUrl);
    }

    private void loadData() {
        String urlText = urlInputEditText.getText().toString().trim();
        if (urlText.isEmpty()) {
            showError(getString(R.string.error_empty_url));
            return;
        }

        if (!isValidHttpUrl(urlText)) {
            showError(getString(R.string.error_invalid_url));
            return;
        }

        lastRequestedUrl = urlText;
        showLoadingState();
        restartUrlLoader(urlText);
    }

    private void restartUrlLoader(String urlText) {
        Bundle args = new Bundle();
        args.putString(UrlContentLoader.ARG_URL, urlText);
        LoaderManager.getInstance(this).restartLoader(URL_LOADER_ID, args, this);
    }

    private boolean isValidHttpUrl(String urlText) {
        try {
            URL url = new URL(urlText);
            String protocol = url.getProtocol();
            return "http".equalsIgnoreCase(protocol) || "https".equalsIgnoreCase(protocol);
        } catch (MalformedURLException exception) {
            return false;
        }
    }

    private void showLoadingState() {
        setLoadingUi(true);
        resultTextView.setText(R.string.loading_message);
    }

    private void showIdleState() {
        setLoadingUi(false);
        if (resultTextView.getText().length() == 0) {
            resultTextView.setText(R.string.result_placeholder);
        }
    }

    private void showError(String message) {
        setLoadingUi(false);
        resultTextView.setText(message);
    }

    private void showResult(String content) {
        setLoadingUi(false);
        resultTextView.setText(content);
    }

    private void setLoadingUi(boolean loading) {
        isLoading = loading;
        loadingProgressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        loadDataButton.setEnabled(!loading);
    }

    @Override
    public Loader<LoaderResult> onCreateLoader(int id, Bundle args) {
        String url = "";
        if (args != null) {
            url = args.getString(UrlContentLoader.ARG_URL, "");
        }
        return new UrlContentLoader(this, url);
    }

    @Override
    public void onLoadFinished(Loader<LoaderResult> loader, LoaderResult data) {
        if (data == null) {
            showError(getString(R.string.error_unknown));
            return;
        }

        if (data.hasError()) {
            showError(data.getErrorMessage());
            return;
        }

        showResult(data.getContentPreview());
    }

    @Override
    public void onLoaderReset(Loader<LoaderResult> loader) {
        // Keep the current UI so a restarted loader or cached result can replace it cleanly.
    }
}
