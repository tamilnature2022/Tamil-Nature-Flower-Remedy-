
package com.tamilnature.shanmugavel;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.JsResult;
import android.webkit.JsPromptResult;

import android.graphics.pdf.PdfDocument;
import android.graphics.Canvas;
import android.graphics.Color;

import android.util.Base64;

import android.view.View;
import android.view.ViewGroup;

import android.widget.FrameLayout;
import android.widget.Toast;
import android.widget.EditText;

import android.content.Intent;
import android.content.ClipData;
import android.net.Uri;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private static final int ASTROLOGY_REQUEST_CODE = 4107;
    private WebView webView;
    private FrameLayout rootLayout;

    private final Handler handler =
            new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);

        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        );

        rootLayout = new FrameLayout(this);
        setContentView(rootLayout);

        webView = new WebView(this);

        rootLayout.addView(
                webView,
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                )
        );

        WebSettings settings = webView.getSettings();

        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);

        webView.addJavascriptInterface(
                new AndroidShareBridge(),
                "AndroidShare"
        );

        webView.addJavascriptInterface(
                new AstrologyBridge(),
                "Astrology"
        );

        webView.setWebViewClient(new WebViewClient());

        // ------------------------------------
        // JAVASCRIPT DIALOG SUPPORT
        // ------------------------------------

        webView.setWebChromeClient(new WebChromeClient() {

            @Override
            public boolean onJsAlert(
                    WebView view,
                    String url,
                    String message,
                    JsResult result) {

                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton("OK",
                                (dialog, which) -> result.confirm())
                        .setOnCancelListener(
                                dialog -> result.cancel())
                        .show();

                return true;
            }

            @Override
            public boolean onJsConfirm(
                    WebView view,
                    String url,
                    String message,
                    JsResult result) {

                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setPositiveButton("ஆம்",
                                (dialog, which) -> result.confirm())
                        .setNegativeButton("இல்லை",
                                (dialog, which) -> result.cancel())
                        .setOnCancelListener(
                                dialog -> result.cancel())
                        .show();

                return true;
            }

            @Override
            public boolean onJsPrompt(
                    WebView view,
                    String url,
                    String message,
                    String defaultValue,
                    JsPromptResult result) {

                EditText input = new EditText(MainActivity.this);
                input.setText(defaultValue);

                new AlertDialog.Builder(MainActivity.this)
                        .setMessage(message)
                        .setView(input)
                        .setPositiveButton("OK",
                                (dialog, which) ->
                                        result.confirm(
                                                input.getText().toString()))
                        .setNegativeButton("Cancel",
                                (dialog, which) -> result.cancel())
                        .setOnCancelListener(
                                dialog -> result.cancel())
                        .show();

                return true;
            }
        });

        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != ASTROLOGY_REQUEST_CODE || resultCode != RESULT_OK || data == null) return;
        String name = data.getStringExtra("tn_astrology_client_name");
        if (name == null || name.trim().isEmpty()) return;
        String mobile = data.getStringExtra("tn_astrology_client_mobile");
        String place = data.getStringExtra("tn_astrology_client_place");
        String clientId = data.getStringExtra("tn_astrology_client_id");
        boolean isNew = data.getBooleanExtra("tn_astrology_client_new", false);
        String historyJson = data.getStringExtra("tn_astrology_history_json");
        if (historyJson == null || historyJson.trim().isEmpty()) historyJson = "[]";
        String payload = "{"
                + "\"id\":" + org.json.JSONObject.quote(clientId == null || clientId.isEmpty() ? "tn_" + System.currentTimeMillis() : clientId) + ","
                + "\"name\":" + org.json.JSONObject.quote(name) + ","
                + "\"mobile\":" + org.json.JSONObject.quote(mobile == null ? "" : mobile) + ","
                + "\"place\":" + org.json.JSONObject.quote(place == null ? "" : place) + ","
                + "\"astrologyHistory\":" + historyJson + "}";
        if (webView != null) {
            webView.evaluateJavascript("window.tnAddClientFromAstrology && window.tnAddClientFromAstrology(" + payload + "," + isNew + ")", null);
        }
    }

    // ------------------------------------
    // ASTROLOGY MODULE BRIDGE
    // ------------------------------------

    private class AstrologyBridge {
        @JavascriptInterface
        public void openAstrology() {
            launchAstrology(null, null, null, null);
        }

        @JavascriptInterface
        public void openAstrologyForClient(String clientId, String name, String mobile, String place) {
            launchAstrology(clientId, name, mobile, place, "[]");
        }

        @JavascriptInterface
        public void openAstrologyForClient(String clientId, String name, String mobile, String place, String clientsJson) {
            launchAstrology(clientId, name, mobile, place, clientsJson);
        }

        private void launchAstrology(String clientId, String name, String mobile, String place) {
            launchAstrology(clientId, name, mobile, place, "[]");
        }

        private void launchAstrology(String clientId, String name, String mobile, String place, String clientsJson) {
            handler.post(() -> {
                try {
                    Intent intent = new Intent(MainActivity.this,
                            com.tamilnature.ephemeratest.MainActivity.class);
                    if (clientId != null) intent.putExtra("tn_master_client_id", clientId);
                    if (name != null) intent.putExtra("tn_master_client_name", name);
                    if (mobile != null) intent.putExtra("tn_master_client_mobile", mobile);
                    if (place != null) intent.putExtra("tn_master_client_place", place);
                    intent.putExtra("tn_master_clients_json", clientsJson == null ? "[]" : clientsJson);
                    startActivityForResult(intent, ASTROLOGY_REQUEST_CODE);
                } catch (Exception e) {
                    showError(e);
                }
            });
        }
    }

    // ------------------------------------
    // ANDROID JAVASCRIPT BRIDGE
    // ------------------------------------

    private class AndroidShareBridge {

        @JavascriptInterface
        public void sharePdf(String base64Pdf, String fileName) {

            try {
                String cleanBase64 = stripDataPrefix(base64Pdf);

                byte[] pdfBytes = Base64.decode(
                        cleanBase64,
                        Base64.DEFAULT
                );

                File outputFile = writePdfFile(
                        pdfBytes,
                        fileName
                );

                handler.post(() -> sharePdfFile(outputFile));

            } catch (Exception e) {
                showError(e);
            }
        }

        @JavascriptInterface
        public void shareHtmlAsPdf(
                String base64Html,
                String fileName
        ) {

            try {
                String cleanBase64 = stripDataPrefix(base64Html);

                byte[] htmlBytes = Base64.decode(
                        cleanBase64,
                        Base64.DEFAULT
                );

                String html = new String(
                        htmlBytes,
                        StandardCharsets.UTF_8
                );

                handler.post(() ->
                        renderHtmlToPdfAndShare(html, fileName)
                );

            } catch (Exception e) {
                showError(e);
            }
        }

        // ------------------------------------
        // SHARE TEXT - ASSESSMENT LINK
        // ------------------------------------

        @JavascriptInterface
        public void shareText(
                String text,
                String chooserTitle
        ) {

            final String safeText =
                    text == null ? "" : text;

            final String safeTitle =
                    (chooserTitle == null || chooserTitle.trim().isEmpty())
                            ? "Share"
                            : chooserTitle;

            handler.post(() ->
                    shareTextMessage(safeText, safeTitle)
            );
        }
    }

    // ------------------------------------
    // ANDROID NATIVE TEXT SHARE
    // ------------------------------------

    private void shareTextMessage(
            String text,
            String chooserTitle
    ) {

        try {

            Intent shareIntent = new Intent(
                    Intent.ACTION_SEND
            );

            shareIntent.setType("text/plain");

            shareIntent.putExtra(
                    Intent.EXTRA_TEXT,
                    text
            );

            startActivity(
                    Intent.createChooser(
                            shareIntent,
                            chooserTitle
                    )
            );

        } catch (Exception e) {

            showError(e);
        }
    }

    // ------------------------------------
    // REMOVE BASE64 PREFIX
    // ------------------------------------

    private String stripDataPrefix(String value) {

        if (value == null) {
            return "";
        }

        int commaIndex = value.indexOf(",");

        if (value.startsWith("data:")
                && commaIndex >= 0) {

            return value.substring(commaIndex + 1);
        }

        return value;
    }

    // ------------------------------------
    // PDF FILE LOCATION
    // ------------------------------------

    private File getReportFolder() throws IOException {

        File folder = new File(
                getCacheDir(),
                "shared_reports"
        );

        if (!folder.exists() && !folder.mkdirs()) {
            throw new IOException("Cannot create PDF folder");
        }

        return folder;
    }

    private String safePdfName(String fileName) {

        if (fileName == null || fileName.trim().isEmpty()) {
            fileName = "TamilNature_Report.pdf";
        }

        fileName = fileName.replaceAll(
                "[^a-zA-Z0-9._-]",
                "_"
        );

        if (!fileName.toLowerCase().endsWith(".pdf")) {
            fileName += ".pdf";
        }

        return fileName;
    }

    private File writePdfFile(
            byte[] bytes,
            String fileName
    ) throws IOException {

        File folder = getReportFolder();

        File outputFile = new File(
                folder,
                safePdfName(fileName)
        );

        try (FileOutputStream outputStream =
                     new FileOutputStream(outputFile)) {

            outputStream.write(bytes);
            outputStream.flush();
        }

        return outputFile;
    }

    // ------------------------------------
    // HTML TO PDF
    // ------------------------------------

    private void renderHtmlToPdfAndShare(
            String html,
            String fileName
    ) {

        WebView pdfWebView = new WebView(this);

        WebSettings settings = pdfWebView.getSettings();

        settings.setJavaScriptEnabled(false);
        settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(true);
        settings.setDefaultTextEncodingName("UTF-8");

        pdfWebView.setVerticalScrollBarEnabled(false);

        FrameLayout.LayoutParams params =
                new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                );

        rootLayout.addView(pdfWebView, params);

        pdfWebView.setAlpha(0.01f);

        pdfWebView.setWebViewClient(new WebViewClient() {

            private boolean pdfStarted = false;

            @Override
            public void onPageFinished(
                    WebView view,
                    String url
            ) {

                if (pdfStarted) {
                    return;
                }

                pdfStarted = true;

                handler.postDelayed(() -> {

                    try {

                        createPdf(pdfWebView, fileName);

                    } catch (Exception e) {

                        showError(e);
                        removeTemporaryWebView(pdfWebView);
                    }

                }, 1800);
            }

            @Override
            public void onReceivedError(
                    WebView view,
                    int errorCode,
                    String description,
                    String failingUrl
            ) {

                showError(new Exception(description));

                removeTemporaryWebView(pdfWebView);
            }
        });

        pdfWebView.loadDataWithBaseURL(
                "file:///android_asset/",
                html,
                "text/html",
                "UTF-8",
                null
        );
    }

    // ------------------------------------
    // CREATE PDF - FULL CONTENT PAGINATION
    // ------------------------------------

    private void createPdf(
            WebView source,
            String fileName
    ) throws Exception {

        PdfDocument document = new PdfDocument();

        try {

            final int pageWidth = 595;
            final int pageHeight = 842;
            final int margin = 28;

            final int printableWidth =
                    pageWidth - (margin * 2);

            final int printableHeight =
                    pageHeight - (margin * 2);

            int webViewWidth = source.getWidth();

            if (webViewWidth <= 0) {
                throw new IOException(
                        "Report width is invalid"
                );
            }

            float webViewScale = source.getScale();

            int fullContentHeight = (int) Math.ceil(
                    source.getContentHeight() * webViewScale
            );

            if (fullContentHeight <= 0) {
                throw new IOException(
                        "Report content is empty"
                );
            }

            int widthSpec = View.MeasureSpec.makeMeasureSpec(
                    webViewWidth,
                    View.MeasureSpec.EXACTLY
            );

            int heightSpec = View.MeasureSpec.makeMeasureSpec(
                    fullContentHeight,
                    View.MeasureSpec.EXACTLY
            );

            source.measure(widthSpec, heightSpec);

            source.layout(
                    0,
                    0,
                    webViewWidth,
                    fullContentHeight
            );

            float pdfScale =
                    (float) printableWidth / webViewWidth;

            float pageContentHeight =
                    printableHeight / pdfScale;

            int totalPages = (int) Math.ceil(
                    fullContentHeight / pageContentHeight
            );

            totalPages = Math.max(1, totalPages);

            for (int i = 0; i < totalPages; i++) {

                PdfDocument.PageInfo pageInfo =
                        new PdfDocument.PageInfo.Builder(
                                pageWidth,
                                pageHeight,
                                i + 1
                        ).create();

                PdfDocument.Page page =
                        document.startPage(pageInfo);

                Canvas canvas = page.getCanvas();

                canvas.drawColor(Color.WHITE);

                canvas.save();

                canvas.translate(margin, margin);

                canvas.clipRect(
                        0,
                        0,
                        printableWidth,
                        printableHeight
                );

                canvas.scale(
                        pdfScale,
                        pdfScale
                );

                canvas.translate(
                        0,
                        -i * pageContentHeight
                );

                source.draw(canvas);

                canvas.restore();

                document.finishPage(page);
            }

            File folder = getReportFolder();

            File outputFile = new File(
                    folder,
                    safePdfName(fileName)
            );

            try (FileOutputStream outputStream =
                         new FileOutputStream(outputFile)) {

                document.writeTo(outputStream);
                outputStream.flush();
            }

            removeTemporaryWebView(source);

            sharePdfFile(outputFile);

        } finally {

            document.close();
        }
    }

    // ------------------------------------
    // REMOVE TEMPORARY WEBVIEW
    // ------------------------------------

    private void removeTemporaryWebView(WebView view) {

        if (view == null) {
            return;
        }

        handler.post(() -> {

            ViewParentCleanup.remove(view);

        });
    }

    // ------------------------------------
    // OPEN ANDROID PDF SHARE
    // ------------------------------------

    private void sharePdfFile(File file) {

        try {

            if (file == null || !file.exists()) {
                throw new IOException("PDF file not found");
            }

            Uri pdfUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    file
            );

            Intent shareIntent = new Intent(
                    Intent.ACTION_SEND
            );

            shareIntent.setType("application/pdf");

            shareIntent.putExtra(
                    Intent.EXTRA_STREAM,
                    pdfUri
            );

            shareIntent.setClipData(
                    ClipData.newUri(
                            getContentResolver(),
                            "TamilNature PDF",
                            pdfUri
                    )
            );

            shareIntent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            startActivity(
                    Intent.createChooser(
                            shareIntent,
                            "Share PDF"
                    )
            );

        } catch (Exception e) {

            showError(e);
        }
    }

    // ------------------------------------
    // ERROR MESSAGE
    // ------------------------------------

    private void showError(Exception e) {

        String message = "Share Error";

        if (e != null && e.getMessage() != null) {
            message += ": " + e.getMessage();
        }

        final String finalMessage = message;

        handler.post(() ->
                Toast.makeText(
                        MainActivity.this,
                        finalMessage,
                        Toast.LENGTH_LONG
                ).show()
        );
    }

    // ------------------------------------
    // ANDROID BACK BUTTON
    // ------------------------------------

    @Override
    public void onBackPressed() {

        if (webView != null && webView.canGoBack()) {

            webView.goBack();

        } else {

            super.onBackPressed();
        }
    }

    // ------------------------------------
    // TEMPORARY WEBVIEW CLEANUP
    // ------------------------------------

    private static class ViewParentCleanup {

        static void remove(WebView view) {

            if (view == null) {
                return;
            }

            android.view.ViewParent parent =
                    view.getParent();

            if (parent instanceof ViewGroup) {

                ((ViewGroup) parent).removeView(view);
            }

            view.stopLoading();
            view.destroy();
        }
    }
}
