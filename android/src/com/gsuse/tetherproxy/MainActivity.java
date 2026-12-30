package com.gsuse.tetherproxy;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputFilter;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ServerSocket;
import java.net.URL;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_NOTIFICATIONS = 10;
    private static final String PREF_ONBOARDING_VERSION = "onboarding_version";
    private static final int ONBOARDING_NONE = 0;
    private static final int ONBOARDING_TOUR = 1;
    private static final int ONBOARDING_DONE = 2;
    private static final int TUT_PORT = 0;
    private static final int TUT_START = 1;
    private static final int TUT_COPY = 2;
    private static final int TUT_DONE = 3;
    private static final int TUT_TOTAL = 4;
    private static final String[] LANG_CODES = {"en", "es", "fr", "de", "pt"};
    private static final String[] LANG_FLAGS = {
            "\uD83C\uDDEC\uD83C\uDDE7",
            "\uD83C\uDDEA\uD83C\uDDF8",
            "\uD83C\uDDEB\uD83C\uDDF7",
            "\uD83C\uDDE9\uD83C\uDDEA",
            "\uD83C\uDDF5\uD83C\uDDF9"
    };
    private static final String[] LANG_NAMES = {"English", "Español", "Français", "Deutsch", "Português"};

    private EditText portEdit;
    private TextView statusTitle;
    private TextView statusDetail;
    private TextView toggleButton;
    private TextView configText;
    private TextView batteryButton;
    private TextView languageButton;
    private TextView copyButton;
    private TextView footerVersion;
    private SegmentBarView segments;
    private LinkIndicatorView linkIndicator;
    private View content;
    private SharedPreferences prefs;
    private boolean receiverRegistered = false;
    private int pendingStartPort = -1;
    private TutorialOverlay tutorialOverlay;
    private Dialog welcomeDialog;
    private int tutorialStep = -1;
    private TextView helpButton;
    private TextView portSuggestion;
    private TextView configGuide;
    private TextView shareButton;
    private Dialog helpDialog;
    private Dialog guideDialog;
    private TextView helpStats;
    private TextView helpTestButton;
    private TextView helpTestResult;
    private TextView helpProxyStatus;
    private TextView helpNetworkStatus;
    private TextView helpNotificationsStatus;
    private TextView helpNotificationsAction;
    private TextView helpBatteryStatus;
    private TextView helpBatteryAction;
    private boolean helpTestRunning = false;
    private int suggestedPort = -1;
    private int suggestedForPort = -1;
    private int searchingSuggestionFor = -1;

    private final Handler uiHandler = new Handler(Looper.getMainLooper());
    private final Runnable helpStatsRunnable = new Runnable() {
        @Override
        public void run() {
            if (helpDialog == null || !helpDialog.isShowing()) {
                return;
            }
            updateHelpStats();
            uiHandler.postDelayed(this, 1000L);
        }
    };

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshUi();
        }
    };

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrap(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().getDecorView().setSystemUiVisibility(0);

        content = findViewById(R.id.content);
        ViewGroup.LayoutParams contentLp = content.getLayoutParams();
        int maxWidth = (int) (560 * getResources().getDisplayMetrics().density);
        contentLp.width = Math.min(getResources().getDisplayMetrics().widthPixels, maxWidth);
        if (contentLp instanceof FrameLayout.LayoutParams) {
            ((FrameLayout.LayoutParams) contentLp).gravity = Gravity.CENTER_HORIZONTAL;
        }
        content.setLayoutParams(contentLp);

        prefs = getSharedPreferences(ProxyService.PREFS, MODE_PRIVATE);
        portEdit = findViewById(R.id.portEdit);
        statusTitle = findViewById(R.id.statusTitle);
        statusDetail = findViewById(R.id.statusDetail);
        toggleButton = findViewById(R.id.toggleButton);
        configText = findViewById(R.id.configText);
        batteryButton = findViewById(R.id.batteryButton);
        languageButton = findViewById(R.id.languageButton);
        copyButton = findViewById(R.id.copyButton);
        footerVersion = findViewById(R.id.footerVersion);
        segments = findViewById(R.id.segments);
        linkIndicator = findViewById(R.id.linkIndicator);
        copyButton.setPaintFlags(copyButton.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        helpButton = findViewById(R.id.helpButton);
        portSuggestion = findViewById(R.id.portSuggestion);
        configGuide = findViewById(R.id.configGuide);
        shareButton = findViewById(R.id.shareButton);
        portSuggestion.setPaintFlags(portSuggestion.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        configGuide.setPaintFlags(configGuide.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        shareButton.setPaintFlags(shareButton.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        helpButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showHelpDialog();
            }
        });
        configGuide.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showGuideDialog();
            }
        });
        shareButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareConfig();
            }
        });
        portSuggestion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                useSuggestedPort();
            }
        });
        try {
            String version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (version != null) {
                footerVersion.setText(version);
            }
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        copyButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText(
                            "TetherProxy configuration", configText.getText().toString()));
                    Toast.makeText(MainActivity.this, R.string.toast_copied, Toast.LENGTH_SHORT).show();
                }
            }
        });

        String currentLang = LocaleHelper.getLang(this);
        languageButton.setText(flagFor(currentLang) + " " + currentLang.toUpperCase(Locale.ROOT) + " ▾");
        languageButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showLanguageDialog();
            }
        });

        portEdit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(5)});
        portEdit.setText(String.valueOf(prefs.getInt(ProxyService.PREF_PORT, 8080)));
        portEdit.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (!ProxyService.isRunning()) {
                    refreshUi();
                }
            }
        });

        toggleButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onToggleClicked();
            }
        });
        batteryButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBatteryClicked();
            }
        });
        refreshUi();

        if (prefs.getInt(PREF_ONBOARDING_VERSION, ONBOARDING_NONE) != ONBOARDING_DONE) {
            content.post(new Runnable() {
                @Override
                public void run() {
                    if (isFinishing() || isDestroyed() || tutorialOverlay != null || welcomeDialog != null) {
                        return;
                    }
                    int state = prefs.getInt(PREF_ONBOARDING_VERSION, ONBOARDING_NONE);
                    if (state == ONBOARDING_TOUR) {
                        startTutorial();
                    } else if (state != ONBOARDING_DONE) {
                        showWelcomeDialog();
                    }
                }
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!receiverRegistered) {
            IntentFilter filter = new IntentFilter(ProxyService.ACTION_STATE_CHANGED);
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(stateReceiver, filter);
            }
            receiverRegistered = true;
        }
        refreshUi();
        if (helpDialog != null && helpDialog.isShowing()) {
            refreshHelpChecklist();
            uiHandler.removeCallbacks(helpStatsRunnable);
            uiHandler.post(helpStatsRunnable);
        }
    }

    @Override
    protected void onPause() {
        uiHandler.removeCallbacks(helpStatsRunnable);
        if (receiverRegistered) {
            try {
                unregisterReceiver(stateReceiver);
            } catch (IllegalArgumentException ignored) {
            }
            receiverRegistered = false;
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        uiHandler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void showLanguageDialog() {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_language);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.dimAmount = 0.45f;
            lp.gravity = Gravity.CENTER;
            window.setAttributes(lp);
            window.setWindowAnimations(android.R.style.Animation_Dialog);
        }

        final String current = LocaleHelper.getLang(this);
        dialog.findViewById(R.id.langClose).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        LinearLayout list = dialog.findViewById(R.id.langList);
        for (int i = 0; i < LANG_CODES.length; i++) {
            final String code = LANG_CODES[i];
            View row = getLayoutInflater().inflate(R.layout.item_language, list, false);
            ((TextView) row.findViewById(R.id.langFlag)).setText(LANG_FLAGS[i]);
            ((TextView) row.findViewById(R.id.langName)).setText(LANG_NAMES[i]);
            boolean selected = code.equals(current);
            row.findViewById(R.id.langCheck).setVisibility(selected ? View.VISIBLE : View.INVISIBLE);
            if (selected) {
                row.setBackgroundResource(R.drawable.bg_lang_row_selected);
            }
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dialog.dismiss();
                    selectLanguage(code);
                }
            });
            list.addView(row);
        }

        dialog.show();
        Window shown = dialog.getWindow();
        if (shown != null) {
            float density = getResources().getDisplayMetrics().density;
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int width = Math.min(screenWidth - (int) (40 * density), (int) (420 * density));
            shown.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            shown.setGravity(Gravity.CENTER);
        }
    }

    private void showWelcomeDialog() {
        final Dialog dialog = new Dialog(this);
        welcomeDialog = dialog;
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_welcome);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.dimAmount = 0.45f;
            lp.gravity = Gravity.CENTER;
            window.setAttributes(lp);
            window.setWindowAnimations(android.R.style.Animation_Dialog);
        }

        TextView skip = dialog.findViewById(R.id.welcomeSkip);
        skip.setPaintFlags(skip.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        final boolean[] startTour = {false};
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                welcomeDialog = null;
                if (startTour[0]) {
                    prefs.edit().putInt(PREF_ONBOARDING_VERSION, ONBOARDING_TOUR).apply();
                    startTutorial();
                } else if (!isFinishing() && !isChangingConfigurations()) {
                    completeOnboarding();
                }
            }
        });
        dialog.findViewById(R.id.welcomeStart).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startTour[0] = true;
                dialog.dismiss();
            }
        });
        skip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });

        dialog.show();
        Window shown = dialog.getWindow();
        if (shown != null) {
            float density = getResources().getDisplayMetrics().density;
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int width = Math.min(screenWidth - (int) (40 * density), (int) (420 * density));
            shown.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
            shown.setGravity(Gravity.CENTER);
        }
    }

    private void completeOnboarding() {
        prefs.edit().putInt(PREF_ONBOARDING_VERSION, ONBOARDING_DONE).apply();
    }

    private void startTutorial() {
        if (tutorialOverlay != null) {
            return;
        }
        ViewGroup root = findViewById(android.R.id.content);
        tutorialOverlay = new TutorialOverlay(this);
        tutorialOverlay.setListener(new TutorialOverlay.Listener() {
            @Override
            public void onTargetClick() {
                onTutorialTargetClick();
            }

            @Override
            public void onSkip() {
                finishTutorial();
            }

            @Override
            public void onAction() {
                onTutorialAction();
            }
        });
        root.addView(tutorialOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        tutorialStep = ProxyService.isRunning() ? TUT_COPY : TUT_PORT;
        showTutorialStep(tutorialStep);
    }

    private void showTutorialStep(int step) {
        if (tutorialOverlay == null) {
            return;
        }
        if (step == TUT_PORT) {
            tutorialOverlay.showStep(1, TUT_TOTAL, findViewById(R.id.portRow),
                    R.string.tutorial_port_title, R.string.tutorial_port_body, false, R.string.tutorial_next);
        } else if (step == TUT_START) {
            tutorialOverlay.showStep(2, TUT_TOTAL, toggleButton,
                    R.string.tutorial_start_title, R.string.tutorial_start_body, true, 0);
        } else if (step == TUT_COPY) {
            tutorialOverlay.showStep(3, TUT_TOTAL, copyButton,
                    R.string.tutorial_copy_title, R.string.tutorial_copy_body, true, 0);
        } else {
            tutorialOverlay.showStep(4, TUT_TOTAL, findViewById(R.id.linkStrip),
                    R.string.tutorial_done_title, R.string.tutorial_done_body, false, R.string.tutorial_done);
        }
    }

    private void onTutorialTargetClick() {
        if (tutorialOverlay == null) {
            return;
        }
        if (tutorialStep == TUT_START) {
            tutorialOverlay.setTargetEnabled(false);
        } else if (tutorialStep == TUT_COPY) {
            tutorialStep = TUT_DONE;
            showTutorialStep(TUT_DONE);
        }
    }

    private void onTutorialAction() {
        if (tutorialOverlay == null) {
            return;
        }
        if (tutorialStep == TUT_PORT) {
            tutorialStep = TUT_START;
            showTutorialStep(TUT_START);
        } else if (tutorialStep == TUT_DONE) {
            finishTutorial();
        }
    }

    private void syncTutorialWithState(boolean running) {
        if (tutorialOverlay == null) {
            return;
        }
        if (tutorialStep == TUT_PORT || tutorialStep == TUT_START) {
            if (running) {
                tutorialStep = TUT_COPY;
                showTutorialStep(TUT_COPY);
            } else if (tutorialStep == TUT_START && ProxyService.getLastError() != null) {
                tutorialOverlay.setBody(R.string.tutorial_start_error);
                tutorialOverlay.setTargetEnabled(true);
            }
        } else if (tutorialStep == TUT_COPY && !running) {
            tutorialStep = TUT_PORT;
            showTutorialStep(TUT_PORT);
        }
    }

    private void finishTutorial() {
        completeOnboarding();
        final TutorialOverlay overlay = tutorialOverlay;
        tutorialOverlay = null;
        tutorialStep = -1;
        if (overlay != null) {
            overlay.dismiss(new Runnable() {
                @Override
                public void run() {
                    ViewGroup parent = (ViewGroup) overlay.getParent();
                    if (parent != null) {
                        parent.removeView(overlay);
                    }
                }
            });
        }
    }

    @Override
    public void onBackPressed() {
        if (tutorialOverlay != null) {
            finishTutorial();
            return;
        }
        super.onBackPressed();
    }

    private void copyToClipboard(String label, String text, int toastRes) {
        ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            Toast.makeText(this, toastRes, Toast.LENGTH_SHORT).show();
        }
    }

    private String currentPacUrl() {
        boolean running = ProxyService.isRunning();
        List<String> addrs = running ? ProxyService.getActiveAddresses() : ProxyService.getLocalIpv4Addresses();
        if (addrs == null || addrs.isEmpty()) {
            addrs = ProxyService.getLocalIpv4Addresses();
        }
        if (addrs == null || addrs.isEmpty()) {
            return null;
        }
        int port = running ? ProxyService.getActivePort() : parsePort();
        if (port < 0) {
            port = prefs.getInt(ProxyService.PREF_PORT, 8080);
        }
        return "http://" + addrs.get(0) + ":" + port + "/proxy.pac";
    }

    private void styleSheetDialog(Dialog dialog) {
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.dimAmount = 0.45f;
            lp.gravity = Gravity.CENTER;
            window.setAttributes(lp);
            window.setWindowAnimations(android.R.style.Animation_Dialog);
        }
    }

    private void sizeScrollDialog(Dialog dialog, int scrollId) {
        Window shown = dialog.getWindow();
        if (shown == null) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        int screenHeight = getResources().getDisplayMetrics().heightPixels;
        int width = Math.min(screenWidth - (int) (40 * density), (int) (420 * density));
        int maxHeight = screenHeight - (int) (96 * density);
        View scroll = dialog.findViewById(scrollId);
        int widthSpec = View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY);
        int heightSpec = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        scroll.measure(widthSpec, heightSpec);
        int height = Math.min(scroll.getMeasuredHeight(), maxHeight);
        ViewGroup.LayoutParams lp = scroll.getLayoutParams();
        lp.width = width;
        lp.height = height;
        scroll.setLayoutParams(lp);
        shown.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        shown.setGravity(Gravity.CENTER);
    }

    private void showGuideDialog() {
        if (guideDialog != null && guideDialog.isShowing()) {
            return;
        }
        final Dialog dialog = new Dialog(this);
        guideDialog = dialog;
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_guide);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        styleSheetDialog(dialog);
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                guideDialog = null;
            }
        });
        dialog.findViewById(R.id.guideClose).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        final String pacUrl = currentPacUrl();
        TextView pacView = dialog.findViewById(R.id.guidePacUrl);
        final TextView copyPac = dialog.findViewById(R.id.guideCopyPac);
        copyPac.setPaintFlags(copyPac.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        if (pacUrl == null) {
            pacView.setText(R.string.config_no_network);
            copyPac.setEnabled(false);
            copyPac.setAlpha(0.5f);
        } else {
            pacView.setText(pacUrl);
            copyPac.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    copyToClipboard("TetherProxy PAC", pacUrl, R.string.toast_pac_copied);
                }
            });
        }
        dialog.show();
        sizeScrollDialog(dialog, R.id.guideScroll);
    }

    private void showHelpDialog() {
        if (helpDialog != null && helpDialog.isShowing()) {
            return;
        }
        final Dialog dialog = new Dialog(this);
        helpDialog = dialog;
        helpTestRunning = false;
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_help);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        styleSheetDialog(dialog);

        helpStats = dialog.findViewById(R.id.helpStats);
        helpTestButton = dialog.findViewById(R.id.helpTestButton);
        helpTestResult = dialog.findViewById(R.id.helpTestResult);
        helpProxyStatus = dialog.findViewById(R.id.helpProxyStatus);
        helpNetworkStatus = dialog.findViewById(R.id.helpNetworkStatus);
        helpNotificationsStatus = dialog.findViewById(R.id.helpNotificationsStatus);
        helpNotificationsAction = dialog.findViewById(R.id.helpNotificationsAction);
        helpBatteryStatus = dialog.findViewById(R.id.helpBatteryStatus);
        helpBatteryAction = dialog.findViewById(R.id.helpBatteryAction);
        TextView replayGuide = dialog.findViewById(R.id.helpReplayGuide);
        replayGuide.setPaintFlags(replayGuide.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        helpNotificationsAction.setPaintFlags(helpNotificationsAction.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        helpBatteryAction.setPaintFlags(helpBatteryAction.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        helpTestButton.setText(R.string.help_test_button);
        helpTestButton.setEnabled(true);
        helpTestButton.setAlpha(1f);
        helpTestResult.setText(R.string.help_test_hint);
        helpTestResult.setTextColor(getColor(R.color.ink_soft));

        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                uiHandler.removeCallbacks(helpStatsRunnable);
                helpDialog = null;
                helpTestRunning = false;
            }
        });
        dialog.findViewById(R.id.helpClose).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        helpTestButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                runHelpTest(dialog);
            }
        });
        helpNotificationsAction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openNotificationSettings();
            }
        });
        helpBatteryAction.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBatteryClicked();
            }
        });
        replayGuide.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                prefs.edit().putInt(PREF_ONBOARDING_VERSION, ONBOARDING_TOUR).apply();
                startTutorial();
            }
        });

        refreshHelpChecklist();
        updateHelpStats();
        dialog.show();
        sizeScrollDialog(dialog, R.id.helpScroll);
        uiHandler.removeCallbacks(helpStatsRunnable);
        uiHandler.post(helpStatsRunnable);
    }

    private void refreshHelpChecklist() {
        if (helpDialog == null || helpStats == null) {
            return;
        }
        boolean running = ProxyService.isRunning();
        helpProxyStatus.setText(running
                ? getString(R.string.help_status_on, ProxyService.getActivePort())
                : getString(R.string.help_status_off));
        helpProxyStatus.setTextColor(getColor(running ? R.color.ink_soft : R.color.ink));

        List<String> addrs = running ? ProxyService.getActiveAddresses() : ProxyService.getLocalIpv4Addresses();
        if ((addrs == null || addrs.isEmpty()) && running) {
            addrs = ProxyService.getLocalIpv4Addresses();
        }
        boolean hasNet = addrs != null && !addrs.isEmpty();
        helpNetworkStatus.setText(hasNet ? addrs.get(0) : getString(R.string.help_network_none));
        helpNetworkStatus.setTextColor(getColor(hasNet ? R.color.ink_soft : R.color.ink));

        boolean notifOk = Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        helpNotificationsStatus.setText(notifOk ? R.string.help_notif_ok : R.string.help_notif_no);
        helpNotificationsStatus.setTextColor(getColor(notifOk ? R.color.ink_soft : R.color.ink));
        helpNotificationsAction.setVisibility(notifOk ? View.GONE : View.VISIBLE);

        boolean batteryOk = isIgnoringBattery();
        helpBatteryStatus.setText(batteryOk ? R.string.help_battery_ok : R.string.help_battery_no);
        helpBatteryStatus.setTextColor(getColor(batteryOk ? R.color.ink_soft : R.color.ink));
        helpBatteryAction.setVisibility(batteryOk ? View.GONE : View.VISIBLE);
    }

    private void updateHelpStats() {
        if (helpStats == null) {
            return;
        }
        if (!ProxyService.isRunning()) {
            helpStats.setText(R.string.help_stats_idle);
            return;
        }
        long started = ProxyService.getSessionStartedAt();
        long elapsedSec = started > 0L ? Math.max(0L, (System.currentTimeMillis() - started) / 1000L) : 0L;
        SpannableStringBuilder sb = new SpannableStringBuilder();
        appendStatValue(sb, getString(R.string.stats_connections),
                String.valueOf(ProxyService.getSessionConnections()), true);
        appendStatValue(sb, getString(R.string.stats_data),
                formatBytes(ProxyService.getSessionBytes()), false);
        appendStatValue(sb, getString(R.string.stats_time), formatDuration(elapsedSec), false);
        helpStats.setText(sb);
    }

    private void appendStatValue(SpannableStringBuilder sb, String label, String value, boolean first) {
        if (!first) {
            int start = sb.length();
            sb.append(" · ");
            sb.setSpan(new ForegroundColorSpan(getColor(R.color.accent_text)),
                    start, sb.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        sb.append(label).append(' ');
        int valueStart = sb.length();
        sb.append(value);
        int valueEnd = sb.length();
        sb.setSpan(new ForegroundColorSpan(getColor(R.color.ink)),
                valueStart, valueEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new StyleSpan(Typeface.BOLD),
                valueStart, valueEnd, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024L) {
            return bytes + " B";
        }
        if (bytes < 1024L * 1024L) {
            return String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0);
        }
        return String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    private static String formatDuration(long seconds) {
        if (seconds < 60L) {
            return seconds + " s";
        }
        long minutes = seconds / 60L;
        if (minutes < 60L) {
            return minutes + " min";
        }
        return String.format(Locale.getDefault(), "%d h %d min", minutes / 60L, minutes % 60L);
    }

    private void runHelpTest(final Dialog dialog) {
        if (helpDialog != dialog || helpTestRunning) {
            return;
        }
        if (!ProxyService.isRunning()) {
            helpTestResult.setText(R.string.help_test_inactive);
            helpTestResult.setTextColor(getColor(R.color.ink));
            return;
        }
        helpTestRunning = true;
        final int port = ProxyService.getActivePort();
        helpTestButton.setEnabled(false);
        helpTestButton.setAlpha(0.5f);
        helpTestButton.setText(R.string.help_testing);
        helpTestResult.setText(R.string.help_testing);
        helpTestResult.setTextColor(getColor(R.color.ink_soft));
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                HttpURLConnection conn = null;
                try {
                    URL url = new URL("https://example.com/");
                    Proxy proxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress("127.0.0.1", port));
                    conn = (HttpURLConnection) url.openConnection(proxy);
                    conn.setConnectTimeout(7000);
                    conn.setReadTimeout(7000);
                    conn.setRequestMethod("GET");
                    conn.setInstanceFollowRedirects(false);
                    conn.setRequestProperty("Connection", "close");
                    int code = conn.getResponseCode();
                    ok = code >= 200 && code < 400;
                } catch (IOException ignored) {
                } catch (RuntimeException ignored) {
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
                final boolean result = ok;
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (helpDialog != dialog) {
                            return;
                        }
                        helpTestRunning = false;
                        helpTestButton.setEnabled(true);
                        helpTestButton.setAlpha(1f);
                        helpTestButton.setText(R.string.help_test_button);
                        if (!ProxyService.isRunning()) {
                            helpTestResult.setText(R.string.help_test_inactive);
                            helpTestResult.setTextColor(getColor(R.color.ink));
                        } else if (result) {
                            helpTestResult.setText(R.string.help_test_ok);
                            helpTestResult.setTextColor(getColor(R.color.ink));
                        } else {
                            helpTestResult.setText(R.string.help_test_fail);
                            helpTestResult.setTextColor(getColor(R.color.accent_text));
                        }
                    }
                });
            }
        }, "help-test");
        t.setDaemon(true);
        t.start();
    }

    private void openNotificationSettings() {
        try {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception ignored) {
            }
        }
    }

    private void shareConfig() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_title));
        send.putExtra(Intent.EXTRA_TEXT, configText.getText().toString());
        try {
            startActivity(Intent.createChooser(send, getString(R.string.share_title)));
        } catch (RuntimeException e) {
            copyToClipboard("TetherProxy configuration", configText.getText().toString(), R.string.toast_copied);
        }
    }

    private void updatePortSuggestion(boolean running) {
        boolean hasError = !running && ProxyService.getLastError() != null
                && ProxyService.getLastErrorPort() > 0;
        if (!hasError) {
            suggestedPort = -1;
            suggestedForPort = -1;
            portSuggestion.setVisibility(View.GONE);
            return;
        }
        int failed = ProxyService.getLastErrorPort();
        if (suggestedForPort == failed && suggestedPort > 0) {
            portSuggestion.setText(getString(R.string.port_suggestion_action, suggestedPort));
            portSuggestion.setVisibility(View.VISIBLE);
        } else {
            portSuggestion.setVisibility(View.GONE);
            if (searchingSuggestionFor != failed) {
                findNextFreePortAsync(failed);
            }
        }
    }

    private void findNextFreePortAsync(final int failedPort) {
        searchingSuggestionFor = failedPort;
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() {
                final int found = findNextFreePort(failedPort);
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (searchingSuggestionFor == failedPort) {
                            searchingSuggestionFor = -1;
                        }
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (!ProxyService.isRunning() && ProxyService.getLastErrorPort() == failedPort
                                && found > 0) {
                            suggestedPort = found;
                            suggestedForPort = failedPort;
                            portSuggestion.setText(getString(R.string.port_suggestion_action, found));
                            portSuggestion.setVisibility(View.VISIBLE);
                        }
                    }
                });
            }
        }, "port-suggestion");
        t.setDaemon(true);
        t.start();
    }

    private static int findNextFreePort(int failedPort) {
        for (int i = 0; i < 200; i++) {
            int candidate = failedPort + 1 + i;
            if (candidate > 65535) {
                candidate = 1024 + (candidate - 65536);
            }
            if (candidate == failedPort) {
                continue;
            }
            ServerSocket ss = null;
            try {
                ss = new ServerSocket();
                ss.setReuseAddress(true);
                ss.bind(new InetSocketAddress("0.0.0.0", candidate));
                return candidate;
            } catch (IOException ignored) {
            } finally {
                if (ss != null) {
                    try {
                        ss.close();
                    } catch (IOException ignored) {
                    }
                }
            }
        }
        return -1;
    }

    private void useSuggestedPort() {
        int candidate = suggestedPort;
        if (candidate <= 0) {
            return;
        }
        ProxyService.clearLastError();
        suggestedPort = -1;
        suggestedForPort = -1;
        portSuggestion.setVisibility(View.GONE);
        portEdit.setText(String.valueOf(candidate));
        portEdit.setSelection(portEdit.getText().length());
        onToggleClicked();
    }

    private static String flagFor(String code) {
        for (int i = 0; i < LANG_CODES.length; i++) {
            if (LANG_CODES[i].equals(code)) {
                return LANG_FLAGS[i];
            }
        }
        return LANG_FLAGS[0];
    }

    private void selectLanguage(String code) {
        if (code.equals(LocaleHelper.getLang(this))) {
            return;
        }
        prefs.edit().putString(LocaleHelper.PREF_LANG, code).apply();
        if (ProxyService.isRunning()) {
            startService(new Intent(this, ProxyService.class).setAction(ProxyService.ACTION_START));
        }
        recreate();
    }

    private int parsePort() {
        String s = portEdit.getText().toString().trim();
        if (s.isEmpty()) {
            return -1;
        }
        try {
            int p = Integer.parseInt(s);
            return (p >= 1024 && p <= 65535) ? p : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void onToggleClicked() {
        if (ProxyService.isRunning()) {
            startService(new Intent(this, ProxyService.class).setAction(ProxyService.ACTION_STOP));
            return;
        }
        int port = parsePort();
        if (port < 0) {
            Toast.makeText(this, R.string.toast_invalid_port, Toast.LENGTH_SHORT).show();
            return;
        }
        prefs.edit().putInt(ProxyService.PREF_PORT, port).apply();
        ProxyService.clearLastError();
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            pendingStartPort = port;
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
            return;
        }
        startProxyService(port);
    }

    private void startProxyService(int port) {
        Intent i = new Intent(this, ProxyService.class)
                .setAction(ProxyService.ACTION_START)
                .putExtra(ProxyService.EXTRA_PORT, port);
        startForegroundService(i);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFICATIONS && pendingStartPort > 0) {
            int port = pendingStartPort;
            pendingStartPort = -1;
            startProxyService(port);
        }
    }

    private void onBatteryClicked() {
        if (isIgnoringBattery()) {
            Toast.makeText(this, R.string.toast_battery_already, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName()));
            startActivity(i);
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            } catch (Exception e2) {
                Toast.makeText(this, R.string.toast_battery_fallback, Toast.LENGTH_LONG).show();
            }
        }
    }

    private boolean isIgnoringBattery() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private void refreshUi() {
        boolean running = ProxyService.isRunning();
        int port = running ? ProxyService.getActivePort() : parsePort();
        int previewPort = port > 0 ? port : prefs.getInt(ProxyService.PREF_PORT, 8080);

        if (running) {
            statusTitle.setText(R.string.status_word_active);
            statusTitle.setTextColor(getColor(R.color.accent_fill));
            segments.setActive(true);
            linkIndicator.setActive(true);
            statusDetail.setText(getString(R.string.status_detail_active, ProxyService.getActivePort()));
            statusDetail.setTextColor(getColor(R.color.ink_soft));
            toggleButton.setText(R.string.btn_stop);
            toggleButton.setBackgroundResource(R.drawable.bg_button_danger);
            toggleButton.setTextColor(getColor(R.color.on_ink));
            portEdit.setEnabled(false);
            portEdit.setAlpha(0.5f);
            String active = String.valueOf(ProxyService.getActivePort());
            if (!portEdit.getText().toString().equals(active)) {
                portEdit.setText(active);
            }
        } else {
            statusTitle.setText(R.string.status_word_stopped);
            statusTitle.setTextColor(getColor(R.color.ink));
            segments.setActive(false);
            linkIndicator.setActive(false);
            String err = ProxyService.getLastError();
            if (err != null) {
                statusDetail.setText(err);
                statusDetail.setTextColor(getColor(R.color.accent_text));
            } else {
                statusDetail.setText(R.string.status_detail_stopped);
                statusDetail.setTextColor(getColor(R.color.ink_soft));
            }
            toggleButton.setText(R.string.btn_start);
            toggleButton.setBackgroundResource(R.drawable.bg_button_primary);
            toggleButton.setTextColor(getColor(R.color.on_accent));
            portEdit.setEnabled(true);
            portEdit.setAlpha(1f);
        }

        List<String> addrs = running ? ProxyService.getActiveAddresses()
                : ProxyService.getLocalIpv4Addresses();
        configText.setText(buildConfig(addrs, previewPort));

        boolean unrestricted = isIgnoringBattery();
        if (unrestricted) {
            batteryButton.setText(R.string.battery_unrestricted);
            batteryButton.setTextColor(getColor(R.color.accent_text));
            batteryButton.setPaintFlags(batteryButton.getPaintFlags() & ~Paint.UNDERLINE_TEXT_FLAG);
        } else {
            batteryButton.setText(R.string.battery_optimized);
            batteryButton.setTextColor(getColor(R.color.ink));
            batteryButton.setPaintFlags(batteryButton.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        }

        syncTutorialWithState(running);
        updatePortSuggestion(running);
        if (helpDialog != null && helpDialog.isShowing()) {
            refreshHelpChecklist();
            updateHelpStats();
        }
    }

    private String buildConfig(List<String> addrs, int port) {
        if (addrs == null || addrs.isEmpty()) {
            return getString(R.string.config_no_network);
        }
        StringBuilder sb = new StringBuilder();
        boolean multi = addrs.size() > 1;
        for (int i = 0; i < addrs.size(); i++) {
            if (i > 0) {
                sb.append("\n\n");
            }
            String ip = addrs.get(i);
            String base = "http://" + ip + ":" + port;
            if (multi) {
                sb.append("# ").append(ip).append('\n');
            }
            sb.append("HTTP_PROXY=").append(base).append('\n');
            sb.append("HTTPS_PROXY=").append(base);
        }
        sb.append("\nNO_PROXY=localhost,127.0.0.1");
        return sb.toString();
    }
}
