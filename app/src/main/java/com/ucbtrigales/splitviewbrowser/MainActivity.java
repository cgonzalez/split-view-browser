// SPDX-FileCopyrightText: 2026 Christian González G.
// SPDX-License-Identifier: GPL-3.0-or-later

package com.ucbtrigales.splitviewbrowser;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainActivity extends Activity {
    private static final String PREFS = "split_view_browser";
    private static final String PREF_FIRST_SITE = "first_site";
    private static final String PREF_SECOND_SITE = "second_site";
    private static final String PREF_LAST_SECOND_SITE = "last_second_site";
    private static final String PREF_SPLIT = "split";
    private static final String PREF_SOFTWARE_RENDERING = "software_rendering";
    private static final String PREF_KEEP_SCREEN_ON = "keep_screen_on";
    private static final String PREF_URL_PREFIX = "site_url_";
    private static final String PREF_NAME_PREFIX = "site_name_";
    private static final String PREF_HEADERS_PREFIX = "site_headers_";
    private static final String PREF_SITE_COUNT = "site_count";
    private static final int DEFAULT_SPLIT = 50;
    private static final int MIN_SPLIT = 25;
    private static final int MAX_SPLIT = 75;
    private static final long CURSOR_HIDE_DELAY_MS = 3000;
    private static final int REQUEST_IMPORT_JSON = 1001;
    private static final int REQUEST_EXPORT_JSON = 1002;
    private static final String AUTHOR_NAME = "Christian González G.";
    private static final String AUTHOR_EMAIL = "chgonzalezg@gmail.com";
    private static final String PROJECT_WEBSITE = "https://cgonzalez.github.io/split-view-browser/";
    private static final String SOURCE_REPOSITORY = "https://github.com/cgonzalez/split-view-browser";
    private static final String GITHUB_SPONSORS = "https://github.com/sponsors/cgonzalez";

    private FrameLayout root;
    private LinearLayout browserContainer;
    private WebView firstWebView;
    private WebView secondWebView;
    private Button settingsButton;
    private LinearLayout floatingControls;
    private Button firstUrlButton;
    private Button secondUrlButton;
    private Button firstReloadButton;
    private Button secondReloadButton;
    private Button showSecondButton;
    private Button closeSecondButton;
    private View panelDivider;
    private TextView firstPercentTip;
    private TextView secondPercentTip;
    private final android.os.Handler uiHandler = new android.os.Handler();
    private final Runnable hidePercentTips = () -> {
        if (firstPercentTip != null) firstPercentTip.setVisibility(View.GONE);
        if (secondPercentTip != null) secondPercentTip.setVisibility(View.GONE);
    };
    private LinearLayout bottomControls;
    private LinearLayout topControls;
    private WebView lastActiveWebView;
    private View remoteCursor;
    private float cursorX;
    private float cursorY;
    private boolean cursorPositioned;
    private boolean remoteSelectPressed;
    private boolean remoteDragging;
    private LinearLayout remoteDragGroup;
    private boolean remoteDragDivider;
    private float remoteDragStartX;
    private int remoteDragStartSplit;
    private final Runnable hideRemoteCursor = () -> {
        if (remoteCursor != null && !remoteDragging) remoteCursor.setVisibility(View.INVISIBLE);
    };
    private final Runnable startRemoteDrag = () -> {
        if (remoteSelectPressed && (remoteDragGroup != null || remoteDragDivider)) {
            remoteDragging = true;
            uiHandler.removeCallbacks(hideRemoteCursor);
            remoteCursor.setVisibility(View.VISIBLE);
        }
    };
    private final ArrayList<String> siteNames = new ArrayList<>();
    private final ArrayList<String> siteUrls = new ArrayList<>();
    // One entry per site, aligned with siteNames/siteUrls: ordered header name -> value.
    private final ArrayList<LinkedHashMap<String, String>> siteHeaders = new ArrayList<>();
    private int firstSiteIndex;
    private int secondSiteIndex;
    private int lastSecondSiteIndex;
    private int splitPercent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        updateScreenAwake(preferences.getBoolean(PREF_KEEP_SCREEN_ON, true));
        loadSites(preferences);
        firstSiteIndex = clampIndex(preferences.getInt(PREF_FIRST_SITE, 0));
        secondSiteIndex = clampSecondIndex(preferences.getInt(PREF_SECOND_SITE, Math.min(1, siteUrls.size() - 1)));
        lastSecondSiteIndex = clampIndex(preferences.getInt(PREF_LAST_SECOND_SITE,
                secondSiteIndex >= 0 ? secondSiteIndex : Math.min(1, siteUrls.size() - 1)));
        splitPercent = clampSplit(preferences.getInt(PREF_SPLIT, DEFAULT_SPLIT));

        createInterface();
        applyLayout();
        loadSite(firstWebView, firstSiteIndex);
        if (secondSiteIndex >= 0) {
            loadSite(secondWebView, secondSiteIndex);
        }
        hideSystemBars();
    }

    private void createInterface() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        browserContainer = new LinearLayout(this);
        root.addView(browserContainer, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        firstWebView = createWebView();
        secondWebView = createWebView();
        lastActiveWebView = firstWebView;
        browserContainer.addView(firstWebView);
        browserContainer.addView(secondWebView);

        settingsButton = createIconButton(R.drawable.ic_settings, R.string.settings);

        GradientDrawable buttonBackground = createControlBackground();
        topControls = new LinearLayout(this);
        topControls.setOrientation(LinearLayout.HORIZONTAL);
        topControls.setBackground(buttonBackground);
        floatingControls = topControls;

        firstUrlButton = createUrlButton(true);
        topControls.addView(firstUrlButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        settingsButton.setOnClickListener(view -> showSettingsDialog());
        // Add settings after reload so the top control order is URL, reload, settings.

        firstReloadButton = createReloadButton(firstWebView);
        topControls.addView(firstReloadButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        showSecondButton = createPanelToggleButton(R.drawable.ic_add, R.string.show_bottom_panel, () -> showSecondPanel());
        topControls.addView(showSecondButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        topControls.addView(settingsButton, new LinearLayout.LayoutParams(dp(48), dp(48)));

        FrameLayout.LayoutParams buttonParams = new FrameLayout.LayoutParams(dp(192), dp(48));
        buttonParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        root.addView(floatingControls, buttonParams);
        bottomControls = new LinearLayout(this);
        bottomControls.setOrientation(LinearLayout.HORIZONTAL);
        bottomControls.setBackground(createControlBackground());
        secondUrlButton = createUrlButton(false);
        secondReloadButton = createReloadButton(secondWebView);
        closeSecondButton = createPanelToggleButton(R.drawable.ic_close, R.string.close_bottom_panel, () -> closeSecondPanel());
        bottomControls.addView(secondUrlButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        bottomControls.addView(secondReloadButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        bottomControls.addView(closeSecondButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        FrameLayout.LayoutParams bottomParams = new FrameLayout.LayoutParams(dp(144), dp(48), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        // Align the three shared actions with the first three columns above while keeping this bar compact.
        bottomParams.leftMargin = -dp(24);
        root.addView(bottomControls, bottomParams);
        firstPercentTip = createPercentTip();
        secondPercentTip = createPercentTip();
        root.addView(firstPercentTip, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        root.addView(secondPercentTip, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        panelDivider = new View(this);
        panelDivider.setBackground(createDividerBackground());
        panelDivider.setContentDescription(getString(R.string.resize_panels));
        panelDivider.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View view, MotionEvent event) {
                if (secondSiteIndex < 0) return false;
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    uiHandler.removeCallbacks(hidePercentTips);
                    uiHandler.postDelayed(hidePercentTips, 900);
                    return true;
                }
                if (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_DOWN) {
                    float extent = isLandscape() ? root.getWidth() : root.getHeight();
                    float position = isLandscape() ? event.getRawX() : event.getRawY();
                    int next = clampSplit(Math.round(position * 100f / Math.max(1f, extent)));
                    if (next != splitPercent) {
                        splitPercent = next;
                        savePreferences();
                        applyLayout();
                    }
                    showPercentTips();
                    return true;
                }
                return event.getActionMasked() == MotionEvent.ACTION_UP
                        || event.getActionMasked() == MotionEvent.ACTION_CANCEL;
            }
        });
        root.addView(panelDivider);
        configureDraggableButton(settingsButton, topControls);
        configureDraggableButton(firstReloadButton, topControls);
        configureDraggableButton(showSecondButton, topControls);
        configureDraggableButton(closeSecondButton, bottomControls);
        configureDraggableButton(secondUrlButton, bottomControls);
        configureDraggableButton(secondReloadButton, bottomControls);
        root.bringChildToFront(panelDivider);
        root.bringChildToFront(floatingControls);
        root.bringChildToFront(bottomControls);
        root.bringChildToFront(firstPercentTip);
        root.bringChildToFront(secondPercentTip);

        remoteCursor = new View(this) {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas canvas) {
                float center = getWidth() / 2f;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.WHITE);
                canvas.drawCircle(center, center, dp(8), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2));
                paint.setColor(Color.BLACK);
                canvas.drawCircle(center, center, dp(8), paint);
                canvas.drawLine(center - dp(4), center, center + dp(4), center, paint);
                canvas.drawLine(center, center - dp(4), center, center + dp(4), paint);
            }
        };
        remoteCursor.setClickable(false);
        remoteCursor.setFocusable(false);
        remoteCursor.setVisibility(View.INVISIBLE);
        root.addView(remoteCursor, new FrameLayout.LayoutParams(dp(24), dp(24)));

        setContentView(root);
    }

    private void showRemoteCursor() {
        if (!cursorPositioned) {
            cursorX = root.getWidth() / 2f;
            cursorY = root.getHeight() / 2f;
            cursorPositioned = true;
        }
        cursorX = Math.max(0, Math.min(root.getWidth() - 1, cursorX));
        cursorY = Math.max(0, Math.min(root.getHeight() - 1, cursorY));
        remoteCursor.setX(cursorX - remoteCursor.getWidth() / 2f);
        remoteCursor.setY(cursorY - remoteCursor.getHeight() / 2f);
        remoteCursor.setVisibility(View.VISIBLE);
        uiHandler.removeCallbacks(hideRemoteCursor);
        uiHandler.postDelayed(hideRemoteCursor, CURSOR_HIDE_DELAY_MS);
    }

    private WebView webViewAtCursor() {
        int[] rootLocation = new int[2];
        int[] viewLocation = new int[2];
        root.getLocationOnScreen(rootLocation);
        for (WebView webView : new WebView[]{firstWebView, secondWebView}) {
            if (webView.getVisibility() != View.VISIBLE) continue;
            webView.getLocationOnScreen(viewLocation);
            float x = cursorX + rootLocation[0] - viewLocation[0];
            float y = cursorY + rootLocation[1] - viewLocation[1];
            if (x >= 0 && x < webView.getWidth() && y >= 0 && y < webView.getHeight()) {
                return webView;
            }
        }
        return null;
    }

    private void scrollAtVerticalEdge(WebView webView, int direction) {
        if (webView == null || !webView.canScrollVertically(direction)) return;
        int[] rootLocation = new int[2];
        int[] viewLocation = new int[2];
        root.getLocationOnScreen(rootLocation);
        webView.getLocationOnScreen(viewLocation);
        float top = viewLocation[1] - rootLocation[1];
        float edge = Math.min(dp(32), webView.getHeight() / 4f);
        if (direction > 0 && cursorY >= top + webView.getHeight() - edge) {
            cursorY = top + webView.getHeight() - edge;
            webView.scrollBy(0, dp(48));
        } else if (direction < 0 && cursorY <= top + edge) {
            cursorY = top + edge;
            webView.scrollBy(0, -dp(48));
        }
    }

    private boolean cursorInside(View view) {
        if (view.getVisibility() != View.VISIBLE) return false;
        int[] rootLocation = new int[2];
        int[] viewLocation = new int[2];
        root.getLocationOnScreen(rootLocation);
        view.getLocationOnScreen(viewLocation);
        float x = cursorX + rootLocation[0] - viewLocation[0];
        float y = cursorY + rootLocation[1] - viewLocation[1];
        return x >= 0 && x < view.getWidth() && y >= 0 && y < view.getHeight();
    }

    private boolean cursorNearDivider() {
        if (secondSiteIndex < 0 || panelDivider.getVisibility() != View.VISIBLE) return false;
        int[] rootLocation = new int[2];
        int[] dividerLocation = new int[2];
        root.getLocationOnScreen(rootLocation);
        panelDivider.getLocationOnScreen(dividerLocation);
        float x = cursorX + rootLocation[0] - dividerLocation[0];
        float y = cursorY + rootLocation[1] - dividerLocation[1];
        // The WebView edge-scroll zone holds the cursor about 32 dp from the divider.
        int margin = dp(40);
        if (isLandscape()) {
            return x >= -margin && x <= panelDivider.getWidth() + margin
                    && y >= 0 && y < panelDivider.getHeight();
        }
        return y >= -margin && y <= panelDivider.getHeight() + margin
                && x >= 0 && x < panelDivider.getWidth();
    }

    private void moveRemoteDivider(int key) {
        boolean landscape = isLandscape();
        int direction = (landscape && key == KeyEvent.KEYCODE_DPAD_RIGHT)
                || (!landscape && key == KeyEvent.KEYCODE_DPAD_DOWN) ? 1
                : (landscape && key == KeyEvent.KEYCODE_DPAD_LEFT)
                || (!landscape && key == KeyEvent.KEYCODE_DPAD_UP) ? -1 : 0;
        if (direction == 0) return;
        int extent = landscape ? root.getWidth() : root.getHeight();
        int step = Math.max(1, Math.round(dp(24) * 100f / Math.max(1, extent)));
        int next = clampSplit(splitPercent + direction * step);
        if (next != splitPercent) {
            splitPercent = next;
            savePreferences();
            applyLayout();
            if (landscape) cursorX = extent * splitPercent / 100f;
            else cursorY = extent * splitPercent / 100f;
        }
        showPercentTips();
    }

    private void moveRemoteDrag(int direction) {
        if (direction == 0) return;
        float panelLeft = 0;
        float panelRight = root.getWidth();
        if (isLandscape() && secondSiteIndex >= 0) {
            if (remoteDragGroup == topControls) {
                panelRight = firstWebView.getWidth();
            } else {
                panelLeft = firstWebView.getWidth();
            }
        }
        float oldX = remoteDragGroup.getX();
        float maxX = Math.max(panelLeft, panelRight - remoteDragGroup.getWidth());
        float newX = Math.max(panelLeft, Math.min(maxX, oldX + direction * dp(24)));
        remoteDragGroup.setX(newX);
        cursorX += newX - oldX;
    }

    private void clickAtRemoteCursor() {
        long now = android.os.SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN,
                cursorX, cursorY, 0);
        MotionEvent up = MotionEvent.obtain(now, now + 10, MotionEvent.ACTION_UP,
                cursorX, cursorY, 0);
        root.dispatchTouchEvent(down);
        root.dispatchTouchEvent(up);
        down.recycle();
        up.recycle();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        boolean direction = key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT
                || key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN;
        boolean select = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        if (remoteDragging && key == KeyEvent.KEYCODE_BACK) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if (remoteDragDivider) {
                    splitPercent = remoteDragStartSplit;
                    savePreferences();
                    applyLayout();
                    if (isLandscape()) cursorX = root.getWidth() * splitPercent / 100f;
                    else cursorY = root.getHeight() * splitPercent / 100f;
                    uiHandler.removeCallbacks(hidePercentTips);
                    uiHandler.postDelayed(hidePercentTips, 900);
                } else {
                    remoteDragGroup.setX(remoteDragStartX);
                }
                remoteDragging = false;
                remoteSelectPressed = false;
                remoteDragGroup = null;
                remoteDragDivider = false;
                showRemoteCursor();
            }
            return true;
        }
        if (root == null || root.getWidth() == 0 || (!direction && !select)) {
            return super.dispatchKeyEvent(event);
        }
        // Dialogs own their own window; leave their keys to the normal focus system.
        if (select) {
            if (event.getAction() == KeyEvent.ACTION_DOWN && !remoteSelectPressed) {
                showRemoteCursor();
                remoteSelectPressed = true;
                remoteDragGroup = cursorInside(topControls) ? topControls
                        : cursorInside(bottomControls) ? bottomControls : null;
                remoteDragDivider = remoteDragGroup == null && cursorNearDivider();
                if (remoteDragDivider) remoteDragStartSplit = splitPercent;
                if (remoteDragGroup != null) {
                    remoteDragStartX = remoteDragGroup.getX();
                }
                if (remoteDragGroup != null || remoteDragDivider) {
                    uiHandler.postDelayed(startRemoteDrag, android.view.ViewConfiguration.getLongPressTimeout());
                }
            } else if (event.getAction() == KeyEvent.ACTION_UP && remoteSelectPressed) {
                uiHandler.removeCallbacks(startRemoteDrag);
                if (!remoteDragging) clickAtRemoteCursor();
                else if (remoteDragDivider) {
                    uiHandler.removeCallbacks(hidePercentTips);
                    uiHandler.postDelayed(hidePercentTips, 900);
                }
                remoteDragging = false;
                remoteSelectPressed = false;
                remoteDragGroup = null;
                remoteDragDivider = false;
                showRemoteCursor();
            }
            return true;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            showRemoteCursor();
            if (direction) {
                if (remoteDragging) {
                    if (remoteDragDivider) {
                        moveRemoteDivider(key);
                    } else {
                        if (key == KeyEvent.KEYCODE_DPAD_LEFT) moveRemoteDrag(-1);
                        if (key == KeyEvent.KEYCODE_DPAD_RIGHT) moveRemoteDrag(1);
                    }
                    showRemoteCursor();
                    return true;
                }
                WebView currentWebView = webViewAtCursor();
                int step = dp(24);
                if (key == KeyEvent.KEYCODE_DPAD_LEFT) cursorX -= step;
                if (key == KeyEvent.KEYCODE_DPAD_RIGHT) cursorX += step;
                if (key == KeyEvent.KEYCODE_DPAD_UP) cursorY -= step;
                if (key == KeyEvent.KEYCODE_DPAD_DOWN) cursorY += step;
                if (key == KeyEvent.KEYCODE_DPAD_UP) scrollAtVerticalEdge(currentWebView, -1);
                if (key == KeyEvent.KEYCODE_DPAD_DOWN) scrollAtVerticalEdge(currentWebView, 1);
                showRemoteCursor();
            }
        }
        return true;
    }

    private GradientDrawable createControlBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(0x99000000);
        background.setCornerRadius(dp(12));
        return background;
    }

    private GradientDrawable createDividerBackground() {
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xFF78909C);
        background.setCornerRadius(dp(4));
        return background;
    }

    private TextView createPercentTip() {
        TextView tip = new TextView(this);
        tip.setTextColor(Color.WHITE);
        tip.setTextSize(15);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(dp(9), dp(4), dp(9), dp(4));
        GradientDrawable chip = new GradientDrawable();
        chip.setColor(0xE6000000);
        chip.setCornerRadius(dp(8));
        chip.setStroke(dp(1), 0xFFCFD8DC);
        tip.setBackground(chip);
        tip.setElevation(dp(8));
        tip.setVisibility(View.GONE);
        return tip;
    }

    private void showPercentTips() {
        uiHandler.removeCallbacks(hidePercentTips);
        firstPercentTip.setText(splitPercent + "%");
        secondPercentTip.setText((100 - splitPercent) + "%");
        firstPercentTip.setVisibility(View.VISIBLE);
        secondPercentTip.setVisibility(View.VISIBLE);
        root.bringChildToFront(firstPercentTip);
        root.bringChildToFront(secondPercentTip);
        float firstCenterX = isLandscape() ? firstWebView.getWidth() / 2f : root.getWidth() / 2f;
        float secondCenterX = isLandscape() ? firstWebView.getWidth() + secondWebView.getWidth() / 2f : root.getWidth() / 2f;
        float firstCenterY = isLandscape() ? root.getHeight() / 2f : firstWebView.getHeight() / 2f;
        float secondCenterY = isLandscape() ? root.getHeight() / 2f : firstWebView.getHeight() + secondWebView.getHeight() / 2f;
        firstPercentTip.setX(firstCenterX - firstPercentTip.getWidth() / 2f);
        firstPercentTip.setY(firstCenterY - firstPercentTip.getHeight() / 2f);
        secondPercentTip.setX(secondCenterX - secondPercentTip.getWidth() / 2f);
        secondPercentTip.setY(secondCenterY - secondPercentTip.getHeight() / 2f);
        root.post(() -> {
            if (firstPercentTip.getVisibility() != View.VISIBLE) return;
            firstPercentTip.setX(firstCenterX - firstPercentTip.getWidth() / 2f);
            firstPercentTip.setY(firstCenterY - firstPercentTip.getHeight() / 2f);
            secondPercentTip.setX(secondCenterX - secondPercentTip.getWidth() / 2f);
            secondPercentTip.setY(secondCenterY - secondPercentTip.getHeight() / 2f);
        });
    }

    private Button createUrlButton(boolean firstPanel) {
        Button button = createIconButton(R.drawable.ic_globe, R.string.choose_url);
        button.setOnClickListener(view -> showPanelUrlDialog(firstPanel));
        return button;
    }

    private Button createIconButton(int iconResource, int description) {
        Button button = new Button(this);
        button.setBackground(createIconBackground(iconResource));
        button.setText("");
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setGravity(Gravity.CENTER);
        button.setAllCaps(false);
        button.setPadding(0, 0, 0, 0);
        button.setContentDescription(getString(description));
        return button;
    }

    private android.graphics.drawable.Drawable createIconBackground(int iconResource) {
        android.graphics.drawable.Drawable icon = getDrawable(iconResource);
        if (icon == null) return null;
        android.graphics.drawable.LayerDrawable background = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{icon});
        background.setLayerSize(0, dp(24), dp(24));
        background.setLayerGravity(0, Gravity.CENTER);
        background.setTint(Color.WHITE);
        return background;
    }

    private Button createReloadButton(WebView target) {
        Button button = createIconButton(R.drawable.ic_refresh, R.string.reload_pages);
        button.setOnClickListener(view -> target.reload());
        return button;
    }

    private Button createPanelToggleButton(int iconResource, int description, Runnable action) {
        Button button = createIconButton(iconResource, description);
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private void showSecondPanel() {
        if (secondSiteIndex >= 0) return;
        secondSiteIndex = clampIndex(lastSecondSiteIndex);
        savePreferences();
        loadSite(secondWebView, secondSiteIndex);
        applyLayout();
    }

    private void closeSecondPanel() {
        if (secondSiteIndex < 0) return;
        lastSecondSiteIndex = secondSiteIndex;
        secondSiteIndex = -1;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putInt(PREF_LAST_SECOND_SITE, lastSecondSiteIndex).apply();
        secondWebView.stopLoading();
        secondWebView.loadUrl("about:blank");
        firstSiteIndex = clampIndex(firstSiteIndex);
        if (lastActiveWebView == secondWebView) lastActiveWebView = firstWebView;
        savePreferences();
        applyLayout();
    }

    private void showPanelUrlDialog(boolean firstPanel) {
        int selected = firstPanel ? firstSiteIndex : secondSiteIndex;
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        content.setPadding(padding, dp(8), padding, 0);

        EditText urlInput = new EditText(this);
        urlInput.setSingleLine(true);
        urlInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlInput.setHint(R.string.enter_url);
        urlInput.setText(selected >= 0 ? siteUrls.get(selected) : "");
        content.addView(urlInput);

        TextView savedLabel = createLabel(R.string.saved_urls);
        content.addView(savedLabel);
        Spinner spinner = createSiteSpinner(selected, false);
        content.addView(spinner);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < siteUrls.size()) urlInput.setText(siteUrls.get(position));
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        new AlertDialog.Builder(this)
                .setTitle(isLandscape()
                        ? (firstPanel ? R.string.choose_left_url : R.string.choose_right_url)
                        : (firstPanel ? R.string.choose_top_url : R.string.choose_bottom_url))
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.apply, (dialog, which) -> {
                    String url = normalizeWebUrl(urlInput.getText().toString().trim());
                    if (!isValidWebUrl(url)) {
                        urlInput.setError(getString(R.string.invalid_url));
                        return;
                    }
                    int index = siteUrls.indexOf(url);
                    if (index < 0) {
                        siteNames.add(Uri.parse(url).getHost());
                        siteUrls.add(url);
                        siteHeaders.add(new LinkedHashMap<>());
                        saveSites();
                        index = siteUrls.size() - 1;
                    }
                    if (firstPanel) {
                        firstSiteIndex = index;
                        savePreferences();
                        loadSite(firstWebView, firstSiteIndex);
                    } else {
                        secondSiteIndex = index;
                        lastSecondSiteIndex = index;
                        savePreferences();
                        loadSite(secondWebView, secondSiteIndex);
                        applyLayout();
                    }
                    hideSystemBars();
                }).setOnDismissListener(dialog -> hideSystemBars()).show();
    }

    private String normalizeWebUrl(String value) {
        if (!value.matches("(?i)^https?://.*")) return "https://" + value;
        return value;
    }

    private WebView createWebView() {
        WebView webView = new WebView(this);
        webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        webView.setBackgroundColor(Color.BLACK);
        webView.setWebViewClient(new WebViewClient());
        webView.setLayerType(getSharedPreferences(PREFS, MODE_PRIVATE)
                .getBoolean(PREF_SOFTWARE_RENDERING, false)
                ? View.LAYER_TYPE_SOFTWARE : View.LAYER_TYPE_NONE, null);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(false);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);

        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);

        webView.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                lastActiveWebView = (WebView) view;
            }
            return false;
        });

        return webView;
    }

    private void configureDraggableButton(Button button, LinearLayout controlGroup) {
        button.setOnTouchListener(new View.OnTouchListener() {
            private float initialTouchX;
            private float initialButtonX;
            private boolean dragged;

            @Override
            public boolean onTouch(View view, MotionEvent event) {
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        initialTouchX = event.getRawX();
                        initialButtonX = controlGroup.getX();
                        dragged = false;
                        return true;

                    case MotionEvent.ACTION_MOVE:
                        float distance = event.getRawX() - initialTouchX;
                        if (Math.abs(distance) >= dp(6)) {
                            dragged = true;
                        }
                        if (dragged) {
                            float panelLeft = 0;
                            float panelRight = root.getWidth();
                            if (isLandscape() && secondSiteIndex >= 0) {
                                if (controlGroup == topControls) {
                                    panelRight = firstWebView.getWidth();
                                } else {
                                    panelLeft = firstWebView.getWidth();
                                }
                            }
                            float minimum = panelLeft;
                            float maximum = Math.max(minimum, panelRight - controlGroup.getWidth());
                            controlGroup.setX(Math.max(minimum, Math.min(maximum, initialButtonX + distance)));
                        }
                        return true;

                    case MotionEvent.ACTION_UP:
                        if (!dragged) {
                            view.performClick();
                        }
                        return true;

                    case MotionEvent.ACTION_CANCEL:
                        return true;

                    default:
                        return false;
                }
            }
        });
    }

    private void showSettingsDialog() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        content.setPadding(padding, dp(8), padding, 0);

        Button configureUrlsButton = new Button(this);
        configureUrlsButton.setText(R.string.configure_urls);
        configureUrlsButton.setAllCaps(false);
        // The listener is attached after the parent dialog is created.
        content.addView(configureUrlsButton);

        SharedPreferences preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        LinearLayout advancedContent = new LinearLayout(this);
        advancedContent.setOrientation(LinearLayout.VERTICAL);
        advancedContent.setVisibility(View.GONE);
        Button advancedButton = new Button(this);
        advancedButton.setAllCaps(false);
        advancedButton.setText("\u25b8  " + getString(R.string.advanced_options));
        advancedButton.setOnClickListener(view -> {
            boolean expand = advancedContent.getVisibility() != View.VISIBLE;
            advancedContent.setVisibility(expand ? View.VISIBLE : View.GONE);
            advancedButton.setText((expand ? "\u25be  " : "\u25b8  ") + getString(R.string.advanced_options));
        });
        content.addView(advancedButton);
        Switch softwareSwitch = addOption(advancedContent, R.string.software_rendering,
                R.string.software_rendering_help, preferences.getBoolean(PREF_SOFTWARE_RENDERING, false));
        Switch screenSwitch = addOption(advancedContent, R.string.keep_screen_on,
                R.string.keep_screen_on_help, preferences.getBoolean(PREF_KEEP_SCREEN_ON, true));
        content.addView(advancedContent);

        Button aboutButton = new Button(this);
        aboutButton.setText("\u24D8  " + getString(R.string.about));
        aboutButton.setAllCaps(false);
        content.addView(aboutButton);

        ScrollView settingsScroll = new ScrollView(this);
        settingsScroll.setFillViewport(true);
        settingsScroll.addView(content);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.settings)
                .setView(settingsScroll)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.apply, null)
                .create();

        configureUrlsButton.setOnClickListener(view -> {
            dialog.dismiss();
            showUrlSettingsDialog();
        });

        aboutButton.setOnClickListener(view -> {
            dialog.dismiss();
            showAboutDialog();
        });

        dialog.setOnShowListener(ignored -> {
            showDialogFocusIndicator(dialog, configureUrlsButton);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            boolean softwareRendering = softwareSwitch.isChecked();
            boolean keepScreenOn = screenSwitch.isChecked();
            preferences.edit().putBoolean(PREF_SOFTWARE_RENDERING, softwareRendering)
                    .putBoolean(PREF_KEEP_SCREEN_ON, keepScreenOn).apply();
            int layerType = softwareRendering ? View.LAYER_TYPE_SOFTWARE : View.LAYER_TYPE_NONE;
            firstWebView.setLayerType(layerType, null);
            secondWebView.setLayerType(layerType, null);
            updateScreenAwake(keepScreenOn);
            savePreferences();
            dialog.dismiss();
            hideSystemBars();
            });
        });

        dialog.setOnDismissListener(ignored -> hideSystemBars());
        dialog.show();
    }

    private void showDialogFocusIndicator(AlertDialog dialog, View initialFocus) {
        View decor = dialog.getWindow().getDecorView();
        decor.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            if (newFocus != null) addFocusOutline(newFocus);
        });
        if (initialFocus != null) initialFocus.requestFocus();
        View focused = decor.findFocus();
        if (focused != null) addFocusOutline(focused);
    }

    private void addFocusOutline(View view) {
        if (!(view instanceof Button || view instanceof Switch || view instanceof EditText
                || view instanceof Spinner)) return;
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(0x332769C5);
        focused.setStroke(dp(3), 0xFF2769C5);
        focused.setCornerRadius(dp(8));
        StateListDrawable outline = new StateListDrawable();
        outline.addState(new int[]{android.R.attr.state_focused}, focused);
        outline.addState(new int[]{}, new ColorDrawable(Color.TRANSPARENT));
        view.setForeground(outline);
    }

    private Switch addOption(LinearLayout parent, int label, int help, boolean checked) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        Switch toggle = new Switch(this);
        toggle.setText(label);
        toggle.setChecked(checked);
        row.addView(toggle, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button helpButton = new Button(this);
        helpButton.setText("\u24d8");
        helpButton.setAllCaps(false);
        helpButton.setPadding(0, 0, 0, 0);
        helpButton.setContentDescription(getString(R.string.option_help, getString(label)));
        helpButton.setOnClickListener(view -> new AlertDialog.Builder(this)
                .setTitle(label).setMessage(help).setPositiveButton(android.R.string.ok, null).show());
        row.addView(helpButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        parent.addView(row);
        return toggle;
    }

    private void updateScreenAwake(boolean keepOn) {
        if (keepOn) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void showAboutDialog() {
        String version = getString(R.string.unknown_version);
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {}

        TextView details = new TextView(this);
        int padding = dp(24);
        details.setPadding(padding, dp(8), padding, dp(8));
        details.setTextSize(15);
        details.setTextColor(Color.DKGRAY);
        details.setAutoLinkMask(android.text.util.Linkify.WEB_URLS | android.text.util.Linkify.EMAIL_ADDRESSES);
        details.setText(getString(R.string.about_body, version, AUTHOR_NAME, AUTHOR_EMAIL,
                PROJECT_WEBSITE, SOURCE_REPOSITORY, GITHUB_SPONSORS));

        AlertDialog aboutDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.about_title)
                .setView(details)
                .setNegativeButton(R.string.close, null)
                .setNeutralButton(R.string.third_party_licenses,
                        (dialog, which) -> showThirdPartyLicenses())
                .setPositiveButton(R.string.github_sponsor, (dialog, which) ->
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_SPONSORS))))
                .create();
        aboutDialog.setOnDismissListener(ignored -> hideSystemBars());
        aboutDialog.show();
    }

    private void showThirdPartyLicenses() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.third_party_licenses)
                .setMessage(R.string.third_party_body)
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void showUrlSettingsDialog() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        content.setPadding(padding, dp(8), padding, dp(8));

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        for (int index = 0; index < siteUrls.size(); index++) {
            addUrlEditorRow(rows, siteNames.get(index), siteUrls.get(index),
                    index < siteHeaders.size() ? siteHeaders.get(index) : new LinkedHashMap<String, String>());
        }
        content.addView(rows);

        Button addButton = createActionButton("\uFF0B  " + getString(R.string.add_url), 0xFF00897B);
        addButton.setOnClickListener(view ->
                addUrlEditorRow(rows, "", "", new LinkedHashMap<String, String>()));
        LinearLayout.LayoutParams fullWidth = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(52));
        fullWidth.setMargins(0, dp(10), 0, dp(8));
        content.addView(addButton, fullWidth);

        LinearLayout separator = new LinearLayout(this);
        separator.setGravity(Gravity.CENTER_VERTICAL);
        View leftLine = new View(this);
        leftLine.setBackgroundColor(0xFFCCCCCC);
        TextView sectionLabel = new TextView(this);
        sectionLabel.setText(R.string.manage_list);
        sectionLabel.setTextColor(0xFF777777);
        sectionLabel.setTextSize(12);
        sectionLabel.setGravity(Gravity.CENTER);
        sectionLabel.setPadding(dp(10), 0, dp(10), 0);
        View rightLine = new View(this);
        rightLine.setBackgroundColor(0xFFCCCCCC);
        separator.addView(leftLine, new LinearLayout.LayoutParams(0, dp(1), 1));
        separator.addView(sectionLabel);
        separator.addView(rightLine, new LinearLayout.LayoutParams(0, dp(1), 1));
        LinearLayout.LayoutParams separatorParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(32));
        content.addView(separator, separatorParams);

        Button importButton = createActionButton("\u21E7  " + getString(R.string.import_json), 0xFF1565C0);
        Button scanButton = createActionButton("\u25A3  " + getString(R.string.scan_qr), 0xFF7B2CBF);
        Button exportButton = createActionButton("\u21E9  " + getString(R.string.export_json), 0xFF1565C0);
        Button qrButton = createActionButton("\u25A6  " + getString(R.string.show_qr), 0xFF7B2CBF);
        exportButton.setOnClickListener(view -> confirmSensitiveExport(this::createJsonFile));
        qrButton.setOnClickListener(view -> confirmSensitiveExport(this::showQrCode));

        LinearLayout managementGrid = new LinearLayout(this);
        managementGrid.setOrientation(LinearLayout.VERTICAL);
        addManagementRow(managementGrid, importButton, scanButton);
        addManagementRow(managementGrid, exportButton, qrButton);
        content.addView(managementGrid);

        ScrollView scrollView = new ScrollView(this);
        scrollView.addView(content);

        AlertDialog urlDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.configure_urls)
                .setView(scrollView)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();

        importButton.setOnClickListener(view -> {
            urlDialog.dismiss();
            openJsonFile();
        });
        scanButton.setOnClickListener(view -> {
            urlDialog.dismiss();
            scanQrCode();
        });

        urlDialog.setOnShowListener(ignored -> {
            showDialogFocusIndicator(urlDialog, addButton);
            urlDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
                ArrayList<String> newNames = new ArrayList<>();
                ArrayList<String> newUrls = new ArrayList<>();
                ArrayList<LinkedHashMap<String, String>> newHeaders = new ArrayList<>();
                for (int index = 0; index < rows.getChildCount(); index++) {
                    LinearLayout item = (LinearLayout) rows.getChildAt(index);
                    LinearLayout row = (LinearLayout) item.getChildAt(0);
                    LinearLayout fieldColumn = (LinearLayout) row.getChildAt(0);
                    EditText nameField = (EditText) fieldColumn.getChildAt(0);
                    EditText urlField = (EditText) fieldColumn.getChildAt(1);
                    String name = nameField.getText().toString().trim();
                    String url = urlField.getText().toString().trim();
                    if (name.isEmpty()) {
                        nameField.setError(getString(R.string.name_required));
                        nameField.requestFocus();
                        return;
                    }
                    if (!isValidWebUrl(url)) {
                        urlField.setError(getString(R.string.invalid_url));
                        urlField.requestFocus();
                        return;
                    }

                    LinkedHashMap<String, String> headerMap = new LinkedHashMap<>();
                    LinearLayout headersSection = (LinearLayout) item.getChildAt(2);
                    LinearLayout headersList = (LinearLayout) headersSection.getChildAt(0);
                    for (int headerIndex = 0; headerIndex < headersList.getChildCount(); headerIndex++) {
                        LinearLayout headerRow = (LinearLayout) headersList.getChildAt(headerIndex);
                        EditText headerNameField = (EditText) headerRow.getChildAt(0);
                        EditText headerValueField = (EditText) headerRow.getChildAt(1);
                        String headerName = headerNameField.getText().toString().trim();
                        String headerValue = headerValueField.getText().toString().trim();
                        if (headerName.isEmpty()) {
                            if (headerValue.isEmpty()) continue;
                            headerNameField.setError(getString(R.string.header_name_required));
                            headerNameField.requestFocus();
                            return;
                        }
                        if (!headerName.matches("[!#$%&'*+.^_`|~0-9A-Za-z-]+")) {
                            headerNameField.setError(getString(R.string.invalid_header_name));
                            headerNameField.requestFocus();
                            return;
                        }
                        headerMap.put(headerName, headerValue);
                    }
                    newNames.add(name);
                    newUrls.add(url);
                    newHeaders.add(headerMap);
                }

                siteNames.clear();
                siteNames.addAll(newNames);
                siteUrls.clear();
                siteUrls.addAll(newUrls);
                siteHeaders.clear();
                siteHeaders.addAll(newHeaders);
                firstSiteIndex = clampIndex(firstSiteIndex);
                secondSiteIndex = clampSecondIndex(secondSiteIndex);
                saveSites();
                savePreferences();
                loadSite(firstWebView, firstSiteIndex);
                if (secondSiteIndex >= 0) {
                    loadSite(secondWebView, secondSiteIndex);
                }
                applyLayout();
                urlDialog.dismiss();
            });

        });

        urlDialog.setOnDismissListener(ignored -> hideSystemBars());
        urlDialog.show();
    }

    // Header values commonly hold credentials (service tokens, API keys); confirm before the
    // list leaves the device via a JSON file or a QR code.
    private void confirmSensitiveExport(Runnable action) {
        if (!hasCustomHeaders()) {
            action.run();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.headers_export_title)
                .setMessage(R.string.headers_export_warning)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.continue_label, (dialog, which) -> action.run())
                .show();
    }

    private boolean hasCustomHeaders() {
        for (Map<String, String> headers : siteHeaders) {
            if (headers != null && !headers.isEmpty()) return true;
        }
        return false;
    }

    private Button createActionButton(String text, int color) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(color);
        button.setTextSize(14);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(8), 0, dp(8), 0);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.TRANSPARENT);
        background.setStroke(dp(1), color);
        background.setCornerRadius(dp(8));
        button.setBackground(background);
        return button;
    }

    private void addManagementRow(LinearLayout grid, Button first, Button second) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams firstParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        firstParams.setMargins(0, dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams secondParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        secondParams.setMargins(dp(4), dp(4), 0, dp(4));
        row.addView(first, firstParams);
        row.addView(second, secondParams);
        grid.addView(row);
    }

    private void addUrlEditorRow(LinearLayout rows, String name, String url, Map<String, String> headers) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), dp(5), dp(8), dp(5));
        GradientDrawable card = new GradientDrawable();
        card.setColor(0xFFF7F7F7);
        card.setStroke(dp(1), 0xFFD5D5D5);
        card.setCornerRadius(dp(8));
        item.setBackground(card);

        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        EditText nameField = new EditText(this);
        nameField.setText(name);
        nameField.setHint(R.string.name_hint);
        nameField.setSingleLine(true);
        nameField.setTextSize(15);
        nameField.setPadding(dp(4), 0, dp(4), 0);
        nameField.setFocusable(true);
        nameField.setFocusableInTouchMode(true);
        nameField.setShowSoftInputOnFocus(true);
        fields.addView(nameField, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(38)));

        EditText urlField = new EditText(this);
        urlField.setText(url);
        urlField.setHint(R.string.url_hint);
        urlField.setSingleLine(true);
        urlField.setTextSize(13);
        urlField.setPadding(dp(4), 0, dp(4), 0);
        urlField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        urlField.setFocusable(true);
        urlField.setFocusableInTouchMode(true);
        urlField.setShowSoftInputOnFocus(true);
        fields.addView(urlField, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(38)));
        row.addView(fields, new LinearLayout.LayoutParams(0, dp(76), 1));

        Button deleteButton = createActionButton("\u2715", 0xFFD32F2F);
        deleteButton.setContentDescription(getString(R.string.delete_url));
        deleteButton.setOnClickListener(view -> {
            if (rows.getChildCount() > 1) {
                rows.removeView(item);
            } else {
                urlField.setError(getString(R.string.one_url_required));
            }
        });
        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        deleteParams.setMargins(dp(8), 0, 0, 0);
        row.addView(deleteButton, deleteParams);
        item.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(88)));

        LinearLayout headersList = new LinearLayout(this);
        headersList.setOrientation(LinearLayout.VERTICAL);
        LinearLayout headersSection = new LinearLayout(this);
        headersSection.setOrientation(LinearLayout.VERTICAL);
        headersSection.setVisibility(View.GONE);
        headersSection.setPadding(dp(10), 0, dp(4), dp(4));
        headersSection.addView(headersList, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Button headersToggle = new Button(this);
        headersToggle.setAllCaps(false);
        headersToggle.setTextSize(13);
        headersToggle.setTextColor(0xFF00897B);
        headersToggle.setBackground(null);
        headersToggle.setPadding(dp(4), 0, 0, 0);
        headersToggle.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        headersToggle.setOnClickListener(view -> {
            boolean expand = headersSection.getVisibility() != View.VISIBLE;
            headersSection.setVisibility(expand ? View.VISIBLE : View.GONE);
            updateHeadersToggle(headersToggle, headersSection, headersList.getChildCount());
        });

        for (Map.Entry<String, String> header : headers.entrySet()) {
            addHeaderRow(headersList, headersToggle, headersSection, header.getKey(), header.getValue());
        }
        updateHeadersToggle(headersToggle, headersSection, headersList.getChildCount());

        LinearLayout headersToggleRow = new LinearLayout(this);
        headersToggleRow.setOrientation(LinearLayout.VERTICAL);
        View sectionDivider = new View(this);
        sectionDivider.setBackgroundColor(0xFFD5D5D5);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(1));
        dividerParams.setMargins(dp(10), 0, dp(10), 0);
        headersToggleRow.addView(sectionDivider, dividerParams);
        LinearLayout toggleControls = new LinearLayout(this);
        toggleControls.setOrientation(LinearLayout.HORIZONTAL);
        toggleControls.setGravity(Gravity.CENTER_VERTICAL);
        toggleControls.setPadding(dp(10), 0, dp(4), 0);
        toggleControls.addView(headersToggle, new LinearLayout.LayoutParams(0, dp(40), 1));

        Button headersHelp = new Button(this);
        headersHelp.setText("\u24d8");
        headersHelp.setAllCaps(false);
        headersHelp.setPadding(0, 0, 0, 0);
        headersHelp.setContentDescription(getString(R.string.option_help, getString(R.string.headers)));
        headersHelp.setOnClickListener(view -> new AlertDialog.Builder(this)
                .setTitle(R.string.headers)
                .setMessage(R.string.headers_help)
                .setPositiveButton(android.R.string.ok, null)
                .show());
        toggleControls.addView(headersHelp, new LinearLayout.LayoutParams(dp(48), dp(40)));
        headersToggleRow.addView(toggleControls, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(40)));
        item.addView(headersToggleRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Button addHeaderButton = createActionButton("\uFF0B  " + getString(R.string.add_header), 0xFF00897B);
        addHeaderButton.setOnClickListener(view ->
                addHeaderRow(headersList, headersToggle, headersSection, "", ""));
        headersSection.addView(addHeaderButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48)));

        item.addView(headersSection, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        itemParams.bottomMargin = dp(10);
        rows.addView(item, itemParams);
    }

    private void updateHeadersToggle(Button toggle, LinearLayout section, int count) {
        boolean expanded = section.getVisibility() == View.VISIBLE;
        String label = count > 0 ? getString(R.string.headers_count, count) : getString(R.string.headers);
        toggle.setText((expanded ? "\u25be  " : "\u25b8  ") + label);
    }

    private void addHeaderRow(LinearLayout list, Button toggle, LinearLayout section, String name, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(2), 0, dp(2));

        EditText nameField = new EditText(this);
        nameField.setText(name);
        nameField.setHint(R.string.header_name_hint);
        nameField.setSingleLine(true);
        nameField.setTextSize(13);
        nameField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        nameField.setFocusable(true);
        nameField.setFocusableInTouchMode(true);
        nameField.setShowSoftInputOnFocus(true);
        row.addView(nameField, new LinearLayout.LayoutParams(0, dp(42), 1));

        EditText valueField = new EditText(this);
        valueField.setText(value);
        valueField.setHint(R.string.header_value_hint);
        valueField.setSingleLine(true);
        valueField.setTextSize(13);
        valueField.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        valueField.setFocusable(true);
        valueField.setFocusableInTouchMode(true);
        valueField.setShowSoftInputOnFocus(true);
        row.addView(valueField, new LinearLayout.LayoutParams(0, dp(42), 1));

        Button deleteButton = createActionButton("\u2715", 0xFFD32F2F);
        deleteButton.setContentDescription(getString(R.string.delete_header));
        deleteButton.setOnClickListener(view -> {
            list.removeView(row);
            updateHeadersToggle(toggle, section, list.getChildCount());
        });
        row.addView(deleteButton, new LinearLayout.LayoutParams(dp(42), dp(42)));

        list.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        updateHeadersToggle(toggle, section, list.getChildCount());
    }

    private void openJsonFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        startActivityForResult(intent, REQUEST_IMPORT_JSON);
    }

    private void createJsonFile() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        intent.putExtra(Intent.EXTRA_TITLE, "split-view-browser-urls.json");
        startActivityForResult(intent, REQUEST_EXPORT_JSON);
    }

    private void scanQrCode() {
        IntentIntegrator integrator = new IntentIntegrator(this);
        integrator.setDesiredBarcodeFormats(java.util.Collections.singleton(IntentIntegrator.QR_CODE));
        integrator.setPrompt(getString(R.string.scan_qr_prompt));
        integrator.setBeepEnabled(false);
        integrator.setOrientationLocked(false);
        integrator.initiateScan();
    }

    private void showQrCode() {
        try {
            String json = createSitesJson();
            BitMatrix matrix = new MultiFormatWriter().encode(json, BarcodeFormat.QR_CODE, 900, 900);
            Bitmap bitmap = Bitmap.createBitmap(matrix.getWidth(), matrix.getHeight(), Bitmap.Config.RGB_565);
            for (int y = 0; y < matrix.getHeight(); y++) {
                for (int x = 0; x < matrix.getWidth(); x++) {
                    bitmap.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            ImageView image = new ImageView(this);
            image.setImageBitmap(bitmap);
            image.setAdjustViewBounds(true);
            int padding = dp(12);
            image.setPadding(padding, padding, padding, padding);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.share_qr)
                    .setView(image)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        } catch (Exception error) {
            Toast.makeText(this, R.string.qr_too_large, Toast.LENGTH_LONG).show();
        }
    }

    private String createSitesJson() throws JSONException {
        JSONObject rootObject = new JSONObject();
        rootObject.put("format", "split-view-browser");
        rootObject.put("version", 2);
        JSONArray sites = new JSONArray();
        for (int index = 0; index < siteUrls.size(); index++) {
            JSONObject site = new JSONObject();
            site.put("name", siteNames.get(index));
            site.put("url", siteUrls.get(index));
            if (index < siteHeaders.size() && !siteHeaders.get(index).isEmpty()) {
                site.put("headers", new JSONObject(headersToJson(siteHeaders.get(index))));
            }
            sites.put(site);
        }
        rootObject.put("sites", sites);
        return rootObject.toString();
    }

    private ImportedSites parseSitesJson(String json) throws JSONException {
        JSONObject rootObject = new JSONObject(json);
        int version = rootObject.optInt("version", -1);
        if (!"split-view-browser".equals(rootObject.optString("format"))
                || (version != 1 && version != 2)) {
            throw new JSONException("Unsupported format");
        }
        JSONArray sites = rootObject.getJSONArray("sites");
        if (sites.length() == 0) throw new JSONException("Empty site list");
        ImportedSites imported = new ImportedSites();
        for (int index = 0; index < sites.length(); index++) {
            JSONObject site = sites.getJSONObject(index);
            String name = site.getString("name").trim();
            String url = site.getString("url").trim();
            if (name.isEmpty() || !isValidWebUrl(url)) throw new JSONException("Invalid site");
            imported.names.add(name);
            imported.urls.add(url);
            imported.headers.add(parseSiteHeaders(site.optJSONObject("headers")));
        }
        return imported;
    }

    private LinkedHashMap<String, String> parseSiteHeaders(JSONObject object) {
        LinkedHashMap<String, String> headers = new LinkedHashMap<>();
        if (object == null) return headers;
        Iterator<String> names = object.keys();
        while (names.hasNext()) {
            String name = names.next();
            headers.put(name, object.optString(name, ""));
        }
        return headers;
    }

    private void handleImportedJson(String json) {
        if (json == null) {
            Toast.makeText(this, R.string.invalid_import, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            ImportedSites imported = parseSitesJson(json);
            new AlertDialog.Builder(this)
                    .setTitle(R.string.import_preview_title)
                    .setMessage(getString(R.string.import_preview_message, imported.urls.size()))
                    .setNegativeButton(R.string.cancel, null)
                    .setNeutralButton(R.string.add_entries, (dialog, which) -> applyImportedSites(imported, false))
                    .setPositiveButton(R.string.replace_entries, (dialog, which) -> applyImportedSites(imported, true))
                    .show();
        } catch (JSONException error) {
            Toast.makeText(this, R.string.invalid_import, Toast.LENGTH_LONG).show();
        }
    }

    private void applyImportedSites(ImportedSites imported, boolean replace) {
        if (replace) {
            siteNames.clear();
            siteUrls.clear();
            siteHeaders.clear();
        }
        HashSet<String> existingUrls = new HashSet<>(siteUrls);
        for (int index = 0; index < imported.urls.size(); index++) {
            String url = imported.urls.get(index);
            if (existingUrls.add(url)) {
                siteNames.add(imported.names.get(index));
                siteUrls.add(url);
                siteHeaders.add(index < imported.headers.size()
                        ? imported.headers.get(index) : new LinkedHashMap<String, String>());
            }
        }
        firstSiteIndex = clampIndex(firstSiteIndex);
        secondSiteIndex = clampSecondIndex(secondSiteIndex);
        saveSites();
        savePreferences();
        loadSite(firstWebView, firstSiteIndex);
        if (secondSiteIndex >= 0) {
            loadSite(secondWebView, secondSiteIndex);
        }
        applyLayout();
        Toast.makeText(this, R.string.import_success, Toast.LENGTH_SHORT).show();
    }

    private String readText(Uri uri) throws IOException {
        StringBuilder text = new StringBuilder();
        try (InputStream input = getContentResolver().openInputStream(uri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) text.append(line);
        }
        return text.toString();
    }

    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        IntentResult scanResult = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (scanResult != null) {
            if (scanResult.getContents() != null) {
                handleImportedJson(scanResult.getContents());
            }
            return;
        }
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            if (requestCode == REQUEST_IMPORT_JSON) {
                handleImportedJson(readText(uri));
            } else if (requestCode == REQUEST_EXPORT_JSON) {
                try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                    if (output == null) throw new IOException("Cannot open output");
                    output.write(createSitesJson().getBytes(StandardCharsets.UTF_8));
                }
                Toast.makeText(this, R.string.export_success, Toast.LENGTH_SHORT).show();
            }
        } catch (IOException | JSONException error) {
            Toast.makeText(this, R.string.file_operation_failed, Toast.LENGTH_LONG).show();
        }
    }

    private static class ImportedSites {
        final ArrayList<String> names = new ArrayList<>();
        final ArrayList<String> urls = new ArrayList<>();
        final ArrayList<LinkedHashMap<String, String>> headers = new ArrayList<>();
    }

    private boolean isValidWebUrl(String url) {
        Uri uri = Uri.parse(url);
        String scheme = uri.getScheme();
        return uri.getHost() != null
                && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme));
    }

    private void loadSites(SharedPreferences preferences) {
        String[] defaultNames = getResources().getStringArray(R.array.site_names);
        String[] defaultUrls = getResources().getStringArray(R.array.site_urls);
        if (defaultNames.length == 0 || defaultNames.length != defaultUrls.length) {
            throw new IllegalStateException("site_names and site_urls must have the same non-zero length");
        }

        int savedCount = preferences.getInt(PREF_SITE_COUNT, -1);
        if (savedCount > 0) {
            for (int index = 0; index < savedCount; index++) {
                siteNames.add(preferences.getString(PREF_NAME_PREFIX + index, getString(R.string.unnamed_site)));
                siteUrls.add(preferences.getString(PREF_URL_PREFIX + index, defaultUrls[0]));
                siteHeaders.add(readSiteHeaders(preferences, index));
            }
        } else {
            for (int index = 0; index < defaultUrls.length; index++) {
                siteNames.add(defaultNames[index]);
                siteUrls.add(preferences.getString(PREF_URL_PREFIX + index, defaultUrls[index]));
                siteHeaders.add(readSiteHeaders(preferences, index));
            }
        }
    }

    private LinkedHashMap<String, String> readSiteHeaders(SharedPreferences preferences, int index) {
        LinkedHashMap<String, String> headers = new LinkedHashMap<>();
        String raw = preferences.getString(PREF_HEADERS_PREFIX + index, "");
        if (raw.isEmpty()) return headers;
        try {
            JSONObject object = new JSONObject(raw);
            Iterator<String> names = object.keys();
            while (names.hasNext()) {
                String name = names.next();
                headers.put(name, object.optString(name, ""));
            }
        } catch (JSONException ignored) {
            // Corrupt entry: fall back to no headers rather than failing startup.
        }
        return headers;
    }

    private String headersToJson(Map<String, String> headers) {
        if (headers == null || headers.isEmpty()) return "";
        JSONObject object = new JSONObject();
        try {
            for (Map.Entry<String, String> header : headers.entrySet()) {
                object.put(header.getKey(), header.getValue());
            }
        } catch (JSONException ignored) {
            return "";
        }
        return object.toString();
    }

    private void saveSites() {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        editor.putInt(PREF_SITE_COUNT, siteUrls.size());
        for (int index = 0; index < siteUrls.size(); index++) {
            editor.putString(PREF_NAME_PREFIX + index, siteNames.get(index));
            editor.putString(PREF_URL_PREFIX + index, siteUrls.get(index));
            editor.putString(PREF_HEADERS_PREFIX + index,
                    headersToJson(index < siteHeaders.size() ? siteHeaders.get(index) : null));
        }
        editor.apply();
    }

    private TextView createLabel(int stringResource) {
        TextView label = new TextView(this);
        label.setText(stringResource);
        label.setTextSize(16);
        label.setTextColor(Color.DKGRAY);
        label.setPadding(0, dp(12), 0, dp(4));
        return label;
    }

    private Spinner createSiteSpinner(int selectedIndex, boolean includeNone) {
        Spinner spinner = new Spinner(this);
        ArrayList<String> choices = new ArrayList<>();
        if (includeNone) {
            choices.add(getString(R.string.none));
        }
        choices.addAll(siteNames);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                choices
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(includeNone ? selectedIndex + 1 : selectedIndex);
        return spinner;
    }

    private void updatePercentages(TextView view, int firstPercent) {
        String firstPosition = isLandscape() ? getString(R.string.left_view) : getString(R.string.top_view);
        String secondPosition = isLandscape() ? getString(R.string.right_view) : getString(R.string.bottom_view);
        view.setText(firstPosition + ": " + firstPercent + "%    "
                + secondPosition + ": " + (100 - firstPercent) + "%");
    }

    private void loadSite(WebView webView, int siteIndex) {
        String url = siteUrls.get(siteIndex);
        Map<String, String> headers = siteIndex < siteHeaders.size() ? siteHeaders.get(siteIndex) : null;
        if (headers == null || headers.isEmpty()) {
            webView.loadUrl(url);
        } else {
            webView.loadUrl(url, headers);
        }
    }

    private void applyLayout() {
        boolean landscape = isLandscape();
        browserContainer.setOrientation(landscape ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);

        if (secondSiteIndex < 0) {
            secondWebView.setVisibility(View.GONE);
            bottomControls.setVisibility(View.GONE);
            showSecondButton.setVisibility(View.VISIBLE);
            showSecondButton.setEnabled(true);
            showSecondButton.setAlpha(1f);
            panelDivider.setVisibility(View.GONE);
            firstWebView.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.MATCH_PARENT
            ));
        } else {
            secondWebView.setVisibility(View.VISIBLE);
            bottomControls.setVisibility(View.VISIBLE);
            showSecondButton.setVisibility(View.VISIBLE);
            showSecondButton.setEnabled(false);
            showSecondButton.setAlpha(0.45f);
            panelDivider.setVisibility(View.VISIBLE);
            if (landscape) {
                firstWebView.setLayoutParams(new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, splitPercent
                ));
                secondWebView.setLayoutParams(new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 100 - splitPercent
                ));
            } else {
                firstWebView.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, splitPercent
                ));
                secondWebView.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 100 - splitPercent
                ));
            }
        }

        root.post(() -> {
            float topCenter = (firstWebView.getWidth() - floatingControls.getWidth()) / 2f;
            floatingControls.setX(Math.max(0, topCenter));
            if (secondSiteIndex >= 0 && !isLandscape()) {
                bottomControls.setX(Math.max(0, (root.getWidth() - bottomControls.getWidth()) / 2f));
                bottomControls.setY(firstWebView.getHeight() + dp(4));
                panelDivider.setX(0);
                panelDivider.setY(firstWebView.getHeight() - dp(4));
                panelDivider.getLayoutParams().width = root.getWidth();
                panelDivider.getLayoutParams().height = dp(8);
            } else if (isLandscape() && secondSiteIndex >= 0) {
                float firstWidth = firstWebView.getWidth();
                float secondWidth = secondWebView.getWidth();
                floatingControls.setX(Math.max(0, (firstWidth - floatingControls.getWidth()) / 2f));
                bottomControls.setX(firstWidth + dp(4) + Math.max(0, (secondWidth - bottomControls.getWidth() - dp(4)) / 2f));
                bottomControls.setY(0);
                panelDivider.setX(firstWebView.getWidth() - dp(4));
                panelDivider.setY(0);
                panelDivider.getLayoutParams().width = dp(8);
                panelDivider.getLayoutParams().height = root.getHeight();
            } else {
                bottomControls.setX((root.getWidth() - bottomControls.getWidth()) / 2f);
                bottomControls.setY(root.getHeight());
                panelDivider.setVisibility(View.GONE);
            }
            panelDivider.requestLayout();
        });
    }

    private boolean isLandscape() {
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    private int clampIndex(int index) {
        return Math.max(0, Math.min(siteUrls.size() - 1, index));
    }

    private int clampSecondIndex(int index) {
        return index < 0 ? -1 : clampIndex(index);
    }

    private int clampSplit(int value) {
        return Math.max(MIN_SPLIT, Math.min(MAX_SPLIT, value));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void savePreferences() {
        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit()
                .putInt(PREF_FIRST_SITE, firstSiteIndex)
                .putInt(PREF_SECOND_SITE, secondSiteIndex)
                .putInt(PREF_SPLIT, splitPercent)
                .apply();
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                );
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            );
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        applyLayout();
        hideSystemBars();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    @Override
    public void onBackPressed() {
        if (lastActiveWebView != null && lastActiveWebView.canGoBack()) {
            lastActiveWebView.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        uiHandler.removeCallbacks(startRemoteDrag);
        uiHandler.removeCallbacks(hideRemoteCursor);
        firstWebView.destroy();
        secondWebView.destroy();
        super.onDestroy();
    }
}
