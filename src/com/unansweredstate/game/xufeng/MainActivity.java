package com.unansweredstate.game.xufeng;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.DialogInterface;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;

/**
 * 主 Activity：装配自绘 GameView 与 1dp 空 EditText（读屏树仅两个节点）。
 * 反馈表单为独立 WebView 模块，与自绘游戏主界面完全隔离；不申请危险权限。
 * 离开界面释放 TTS / SoundPool / MediaPlayer / WebView。
 */
public class MainActivity extends Activity {

    /** 反馈提交地址占位常量：后续可换线上 URL；当前本地占位提交后仅展示感谢文案 */
    public static final String FEEDBACK_SUBMIT_URL = "";
    private static final String CONTACT_EMAIL = "user253766@hotmail.com";

    private Game game;
    private GameView view;
    private FrameLayout root;
    private WebView feedbackView;
    private boolean feedbackOpen;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        game = new Game(this);
        view = new GameView(this, game);

        game.onRequestReset = new Runnable() {
            @Override public void run() { confirmReset(); }
        };
        game.onRequestFeedback = new Runnable() {
            @Override public void run() { showFeedback(); }
        };
        game.onRequestCopyContact = new Runnable() {
            @Override public void run() { copyContact(); }
        };
        game.onExitGame = new Runnable() {
            @Override public void run() { finish(); }
        };

        root = new FrameLayout(this);
        root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        root.setContentDescription("");
        root.addView(view, new FrameLayout.LayoutParams(-1, -1));

        // 无用占位编辑框：1dp、alpha 0.02、空文本、不可聚焦，读屏树里多一个可忽略节点
        EditText dead = new EditText(this);
        dead.setWidth(1);
        dead.setHeight(1);
        dead.setAlpha(0.02f);
        dead.setText("");
        dead.setInputType(InputType.TYPE_CLASS_TEXT);
        dead.setFocusable(false);
        dead.setFocusableInTouchMode(false);
        dead.setClickable(false);
        dead.setLongClickable(false);
        dead.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        dead.setPadding(0, 0, 0, 0);
        root.addView(dead, new FrameLayout.LayoutParams(1, 1));

        setContentView(root);
        immersive();
    }

    private void immersive() {
        View d = getWindow().getDecorView();
        d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (has) immersive();
    }

    // ---------------- 反馈 WebView（独立模块） ----------------

    private void showFeedback() {
        if (feedbackView == null) {
            feedbackView = new WebView(this);
            WebSettings ws = feedbackView.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setAllowFileAccess(false);
            ws.setAllowContentAccess(false);
            // 不向内置无障碍层额外暴露热区
            feedbackView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            feedbackView.setWebViewClient(new WebViewClient() {
                @Override public void onPageFinished(WebView wv, String url) {
                    injectFeedbackLabels();
                }
            });
            root.addView(feedbackView, new FrameLayout.LayoutParams(-1, -1));
        }
        feedbackView.setVisibility(View.VISIBLE);
        feedbackView.loadUrl("file:///android_asset/feedback.html");
        feedbackOpen = true;
        injectFeedbackLabels();
    }

    private void injectFeedbackLabels() {
        if (feedbackView == null) return;
        String js = "applyTexts(" + feedbackJson() + ");";
        try {
            feedbackView.evaluateJavascript(js, null);
        } catch (Throwable ignored) {
        }
    }

    private String feedbackJson() {
        StringBuilder sb = new StringBuilder("{");
        sb.append("title:").append(jsStr(game.i18n.t("feedback_title")));
        sb.append(",nickname:").append(jsStr(game.i18n.t("feedback_nickname")));
        sb.append(",type:").append(jsStr(game.i18n.t("feedback_type")));
        sb.append(",bug:").append(jsStr(game.i18n.t("feedback_type_bug")));
        sb.append(",experience:").append(jsStr(game.i18n.t("feedback_type_experience")));
        sb.append(",other:").append(jsStr(game.i18n.t("feedback_type_other")));
        sb.append(",desc:").append(jsStr(game.i18n.t("feedback_desc")));
        sb.append(",contact:").append(jsStr(game.i18n.t("feedback_contact")));
        sb.append(",submit:").append(jsStr(game.i18n.t("feedback_submit")));
        sb.append(",thanks:").append(jsStr(game.i18n.t("feedback_thanks")));
        sb.append(",url:").append(jsStr(FEEDBACK_SUBMIT_URL));
        sb.append("}");
        return sb.toString();
    }

    private static String jsStr(String s) {
        if (s == null) s = "";
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '"' || ch == '\\') sb.append('\\');
            sb.append(ch);
        }
        sb.append("\"");
        return sb.toString();
    }

    private void closeFeedback() {
        feedbackOpen = false;
        if (feedbackView != null) {
            try { feedbackView.stopLoading(); } catch (Throwable ignored) {}
            feedbackView.setVisibility(View.GONE);
            feedbackView.loadUrl("about:blank");
        }
    }

    // ---------------- 联系作者 ----------------

    private void copyContact() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("email", CONTACT_EMAIL));
            }
        } catch (Throwable ignored) {
        }
        game.audio.narrate(game.i18n.t("contact_copied"));
    }

    // ---------------- 重置确认 ----------------

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle(game.i18n.t("reset_title"))
                .setMessage(game.i18n.t("reset_msg"))
                .setPositiveButton(game.i18n.t("reset_confirm"), new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface di, int w) {
                        game.settings.resetProgress();
                        game.audio.narrate(game.i18n.t("reset_confirm"));
                    }
                })
                .setNegativeButton(game.i18n.t("reset_cancel"), null)
                .show();
    }

    // ---------------- 生命周期 ----------------

    @Override protected void onResume() {
        super.onResume();
        if (view != null) view.resume();
        if (feedbackView != null) {
            try { feedbackView.onResume(); } catch (Throwable ignored) {}
        }
    }

    @Override protected void onPause() {
        super.onPause();
        if (view != null) view.pause();
        if (game != null) {
            game.audio.stopVoice();
            game.audio.releaseBgm();
            game.audio.stopAmb();
            game.audio.stopNarration();
        }
        if (feedbackView != null) {
            try { feedbackView.onPause(); } catch (Throwable ignored) {}
        }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (feedbackView != null) {
            try { feedbackView.destroy(); } catch (Throwable ignored) {}
            feedbackView = null;
        }
        if (game != null) game.audio.release();
    }

    @Override public void onBackPressed() {
        // 先退出反馈 WebView，再退回游戏界面
        if (feedbackOpen) { closeFeedback(); return; }
        if (game == null) { super.onBackPressed(); return; }
        switch (game.state) {
            case Game.ST_OPTIONS:
            case Game.ST_HELP:
            case Game.ST_CAMP:
            case Game.ST_HERO:
            case Game.ST_RESULT:
            case Game.ST_BATTLE:
                game.back();
                return;
            default:
                super.onBackPressed();
        }
    }
}
