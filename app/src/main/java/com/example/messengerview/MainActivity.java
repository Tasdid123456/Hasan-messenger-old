package com.example.messengerview;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private EditText etUrl;
    private Button navHome, navPeople, navStories, navGames;

    private ValueCallback<Uri[]> filePathCallback;
    private static final int FILE_CHOOSER_REQUEST = 2002;
    private static final int PERMISSION_REQUEST_CODE = 1001;

    private static final String PREFS_NAME = "HasanMessengerPrefs";
    private static final String KEY_DESKTOP_MODE = "desktop_mode";

    private static final String MESSENGER_URL = "https://www.facebook.com/messages";
    private static final String PEOPLE_URL = "https://www.facebook.com/friends";
    private static final String STORIES_URL = "https://www.facebook.com/stories";
    private static final String GAMES_URL = "https://www.facebook.com/gaming";
    private static final String NOTIF_URL = "https://www.facebook.com/notifications";

    private static final String DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final String MOBILE_UA = "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";

    private boolean isDesktopMode = true;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        isDesktopMode = prefs.getBoolean(KEY_DESKTOP_MODE, true);

        // ব্রাউজারের সম্পূর্ণ ডিজাইন তৈরি
        setContentView(createBrowserLayout());

        // ক্যামেরা ও মাইক্রোফোন পারমিশন
        checkAndRequestPermissions();

        // কুকি ও WebView সেটআপ (অল-টাইম লগইনের জন্য)
        setupWebView();

        // সরাসরি মেসেঞ্জার লোড করা
        webView.loadUrl(MESSENGER_URL);
    }

    private View createBrowserLayout() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        // ১. উপরের নীল হেডার বার (ছবির মতো)
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setBackgroundColor(Color.parseColor("#005EFF"));
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12), dp(8), dp(10), dp(8));
        header.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(56)
        ));

        // বামপাশের প্রোফাইল ব্যাজ আইকন
        TextView avatarBadge = new TextView(this);
        avatarBadge.setText("👤");
        avatarBadge.setTextSize(18);
        avatarBadge.setGravity(Gravity.CENTER);
        GradientDrawable avatarBg = new GradientDrawable();
        avatarBg.setShape(GradientDrawable.OVAL);
        avatarBg.setColor(Color.parseColor("#E3F2FD"));
        avatarBg.setStroke(dp(2), Color.WHITE);
        avatarBadge.setBackground(avatarBg);
        LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(dp(38), dp(38));
        avatarParams.setMargins(0, 0, dp(8), 0);
        avatarBadge.setLayoutParams(avatarParams);
        header.addView(avatarBadge);

        // সবুজ Active ডট
        TextView greenDot = new TextView(this);
        greenDot.setText("● ");
        greenDot.setTextColor(Color.parseColor("#00E676"));
        greenDot.setTextSize(12);
        header.addView(greenDot);

        // ২ লাইনের টাইটেল
        TextView title = new TextView(this);
        title.setText("HASAN OLD\nMESSENGER");
        title.setTextColor(Color.WHITE);
        title.setTextSize(15);
        title.setMaxLines(2);
        title.setTypeface(null, Typeface.BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        // বেল আইকন (নোটিফিকেশন)
        Button btnBell = createIconButton("🔔", Color.WHITE, 18);
        btnBell.setOnClickListener(v -> webView.loadUrl(NOTIF_URL));
        header.addView(btnBell);

        // সেটিংস আইকন
        Button btnSettings = createIconButton("⚙", Color.WHITE, 20);
        btnSettings.setOnClickListener(v -> showSettingsDialog());
        header.addView(btnSettings);

        root.addView(header);

        // ২. URL বার (Home + Lock + Address + [1] + ⋮)
        LinearLayout urlBar = new LinearLayout(this);
        urlBar.setOrientation(LinearLayout.HORIZONTAL);
        urlBar.setBackgroundColor(Color.WHITE);
        urlBar.setGravity(Gravity.CENTER_VERTICAL);
        urlBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        urlBar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)
        ));

        Button btnHome = createIconButton("🏠", Color.parseColor("#222222"), 18);
        btnHome.setOnClickListener(v -> {
            setActiveTab(navHome);
            webView.loadUrl(MESSENGER_URL);
        });
        urlBar.addView(btnHome);

        // গোল পিল আকৃতির URL বক্স
        LinearLayout urlPill = new LinearLayout(this);
        urlPill.setOrientation(LinearLayout.HORIZONTAL);
        urlPill.setGravity(Gravity.CENTER_VERTICAL);
        urlPill.setPadding(dp(10), 0, dp(10), 0);
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setColor(Color.parseColor("#F0F2F5"));
        pillBg.setCornerRadius(dp(20));
        urlPill.setBackground(pillBg);
        LinearLayout.LayoutParams pillParams = new LinearLayout.LayoutParams(0, dp(36), 1f);
        pillParams.setMargins(dp(6), 0, dp(6), 0);
        urlPill.setLayoutParams(pillParams);

        TextView lockIcon = new TextView(this);
        lockIcon.setText("🔒 ");
        lockIcon.setTextSize(12);
        urlPill.addView(lockIcon);

        etUrl = new EditText(this);
        etUrl.setText(MESSENGER_URL);
        etUrl.setSingleLine(true);
        etUrl.setTextSize(13);
        etUrl.setTextColor(Color.parseColor("#222222"));
        etUrl.setBackgroundColor(Color.TRANSPARENT);
        etUrl.setImeOptions(EditorInfo.IME_ACTION_GO);
        etUrl.setPadding(0, 0, 0, 0);
        etUrl.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        etUrl.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                loadTypedUrl();
                return true;
            }
            return false;
        });
        urlPill.addView(etUrl);
        urlBar.addView(urlPill);

        // [1] ট্যাব বক্স বাটন (রিলোড)
        TextView tabBox = new TextView(this);
        tabBox.setText("1");
        tabBox.setTextSize(12);
        tabBox.setTypeface(null, Typeface.BOLD);
        tabBox.setTextColor(Color.parseColor("#222222"));
        tabBox.setGravity(Gravity.CENTER);
        GradientDrawable boxBg = new GradientDrawable();
        boxBg.setColor(Color.WHITE);
        boxBg.setCornerRadius(dp(4));
        boxBg.setStroke(dp(2), Color.parseColor("#333333"));
        tabBox.setBackground(boxBg);
        LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(dp(22), dp(22));
        tabParams.setMargins(dp(4), 0, dp(6), 0);
        tabBox.setLayoutParams(tabParams);
        tabBox.setOnClickListener(v -> webView.reload());
        urlBar.addView(tabBox);

        // ⋮ মেনু বাটন
        Button btnMenu = createIconButton("⋮", Color.parseColor("#222222"), 20);
        btnMenu.setOnClickListener(v -> showSettingsDialog());
        urlBar.addView(btnMenu);

        root.addView(urlBar);

        // উপরের ডিভাইডার লাইন
        View topDivider = new View(this);
        topDivider.setBackgroundColor(Color.parseColor("#E0E0E0"));
        topDivider.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ));
        root.addView(topDivider);

        // ৩. মূল WebView স্ক্রিন
        webView = new WebView(this);
        webView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));
        root.addView(webView);

        // নিচের ডিভাইডার লাইন
        View bottomDivider = new View(this);
        bottomDivider.setBackgroundColor(Color.parseColor("#E0E0E0"));
        bottomDivider.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ));
        root.addView(bottomDivider);

        // ৪. নিচের নেভিগেশন বার (Home | People | Stories | Games)
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setBackgroundColor(Color.WHITE);
        bottomBar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54)
        ));

        navHome = createBottomNavButton("🏠\nHome", true);
        navHome.setOnClickListener(v -> {
            setActiveTab(navHome);
            webView.loadUrl(MESSENGER_URL);
        });
        bottomBar.addView(navHome);

        navPeople = createBottomNavButton("👥\nPeople", false);
        navPeople.setOnClickListener(v -> {
            setActiveTab(navPeople);
            webView.loadUrl(PEOPLE_URL);
        });
        bottomBar.addView(navPeople);

        navStories = createBottomNavButton("🎞\nStories", false);
        navStories.setOnClickListener(v -> {
            setActiveTab(navStories);
            webView.loadUrl(STORIES_URL);
        });
        bottomBar.addView(navStories);

        navGames = createBottomNavButton("🎮\nGames", false);
        navGames.setOnClickListener(v -> {
            setActiveTab(navGames);
            webView.loadUrl(GAMES_URL);
        });
        bottomBar.addView(navGames);

        root.addView(bottomBar);
        return root;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        // সবার আগে CookieManager চালু করা
        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUserAgentString(isDesktopMode ? DESKTOP_UA : MOBILE_UA);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        request.grant(request.getResources());
                    }
                });
            }

            // মেসেঞ্জারে ছবি/ফাইল পাঠানোর জন্য গ্যালারি ওপেন
            @Override
            public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> filePathCallback, FileChooserParams fileChooserParams) {
                if (MainActivity.this.filePathCallback != null) {
                    MainActivity.this.filePathCallback.onReceiveValue(null);
                }
                MainActivity.this.filePathCallback = filePathCallback;
                Intent intent = fileChooserParams.createIntent();
                try {
                    startActivityForResult(intent, FILE_CHOOSER_REQUEST);
                } catch (Exception e) {
                    MainActivity.this.filePathCallback = null;
                    return false;
                }
                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                // প্লে-স্টোর বা বাইরের অ্যাপে পাঠানো আটকাবে
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    return true;
                }
                // বন্ধ হয়ে যাওয়া messenger.com-এ গেলে facebook.com/messages-এ রাখবে
                if (url.contains("messenger.com")) {
                    view.loadUrl(MESSENGER_URL);
                    return true;
                }
                return false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (etUrl != null && url != null) {
                    etUrl.setText(url);
                }
                // প্রতিবার পেজ লোড হলেই কুকি স্থায়ীভাবে সেভ করবে
                CookieManager.getInstance().flush();
                injectScriptFromAssets("content/call-background.js");
            }
        });
    }

    private void showSettingsDialog() {
        String modeOption = isDesktopMode ? "📱 Mobile View চালু করুন" : "🖥 Desktop View চালু করুন (Messenger-এর জন্য সেরা)";
        String[] options = {
                "💬 Messenger-এ যান",
                "↻ পেজ রিফ্রেশ করুন",
                modeOption,
                "⬅ এক ধাপ পেছনে যান"
        };

        new AlertDialog.Builder(this)
                .setTitle("HASAN OLD MESSENGER")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        setActiveTab(navHome);
                        webView.loadUrl(MESSENGER_URL);
                    } else if (which == 1) {
                        webView.reload();
                    } else if (which == 2) {
                        isDesktopMode = !isDesktopMode;
                        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                                .edit()
                                .putBoolean(KEY_DESKTOP_MODE, isDesktopMode)
                                .apply();
                        webView.getSettings().setUserAgentString(isDesktopMode ? DESKTOP_UA : MOBILE_UA);
                        Toast.makeText(this, isDesktopMode ? "Desktop Mode চালু হয়েছে" : "Mobile Mode চালু হয়েছে", Toast.LENGTH_SHORT).show();
                        webView.reload();
                    } else if (which == 3 && webView.canGoBack()) {
                        webView.goBack();
                    }
                })
                .show();
    }

    private void loadTypedUrl() {
        String input = etUrl.getText().toString().trim();
        if (!input.isEmpty()) {
            if (!input.startsWith("http://") && !input.startsWith("https://")) {
                input = "https://" + input;
            }
            webView.loadUrl(input);
        }
    }

    private void setActiveTab(Button active) {
        navHome.setTextColor(Color.parseColor("#666666"));
        navPeople.setTextColor(Color.parseColor("#666666"));
        navStories.setTextColor(Color.parseColor("#666666"));
        navGames.setTextColor(Color.parseColor("#666666"));
        active.setTextColor(Color.parseColor("#005EFF"));
    }

    private Button createIconButton(String text, int color, int sizeSp) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(color);
        btn.setTextSize(sizeSp);
        btn.setBackgroundColor(Color.TRANSPARENT);
        btn.setPadding(dp(6), 0, dp(6), 0);
        btn.setMinWidth(0);
        btn.setMinimumWidth(0);
        return btn;
    }

    private Button createBottomNavButton(String text, boolean active) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(Color.parseColor(active ? "#005EFF" : "#666666"));
        btn.setTextSize(11);
        btn.setAllCaps(false);
        btn.setBackgroundColor(Color.TRANSPARENT);
        btn.setPadding(0, dp(4), 0, dp(4));
        btn.setLayoutParams(new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f
        ));
        return btn;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void checkAndRequestPermissions() {
        String[] permissions = {
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO
        };
        List<String> needed = new ArrayList<>();
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                needed.add(perm);
            }
        }
        if (!needed.isEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toArray(new String[0]), PERMISSION_REQUEST_CODE);
        }
    }

    private void injectScriptFromAssets(String assetPath) {
        try {
            InputStream is = getAssets().open(assetPath);
            BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            reader.close();
            webView.evaluateJavascript(sb.toString(), null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_CHOOSER_REQUEST) {
            if (filePathCallback != null) {
                Uri[] results = WebChromeClient.FileChooserParams.parseResult(resultCode, data);
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onStop() {
        super.onStop();
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onDestroy() {
        CookieManager.getInstance().flush();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
