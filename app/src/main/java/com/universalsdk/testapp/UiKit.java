package com.universalsdk.testapp;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public class UiKit {

    public static final int BG = Color.parseColor("#0B0C10");
    public static final int CARD = Color.parseColor("#161822");
    public static final int CARD_ALT = Color.parseColor("#1F2230");
    public static final int BORDER = Color.parseColor("#2A2E40");
    public static final int ACCENT = Color.parseColor("#0A84FF");
    public static final int GREEN = Color.parseColor("#30D158");
    public static final int RED = Color.parseColor("#FF453A");
    public static final int ORANGE = Color.parseColor("#FF9F0A");
    public static final int TEXT = Color.parseColor("#F5F7FA");
    public static final int MUTED = Color.parseColor("#8E93A6");

    public static int dp(Context ctx, int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }

    public static GradientDrawable rounded(Context ctx, int fillColor, int radiusDp, int strokeColor) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(ctx, radiusDp));
        if (strokeColor != 0) {
            gd.setStroke(dp(ctx, 1), strokeColor);
        }
        return gd;
    }

    public static LinearLayout card(Context ctx) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(rounded(ctx, CARD, 16, BORDER));
        int p = dp(ctx, 14);
        box.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 12);
        box.setLayoutParams(lp);
        return box;
    }

    public static TextView text(Context ctx, String str, float sizeSp, int color, boolean bold) {
        TextView tv = new TextView(ctx);
        tv.setText(str);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    public static TextView pill(Context ctx, String str, int bgColor, int textColor) {
        TextView tv = text(ctx, str, 11, textColor, true);
        tv.setBackground(rounded(ctx, bgColor, 20, 0));
        tv.setPadding(dp(ctx, 10), dp(ctx, 5), dp(ctx, 10), dp(ctx, 5));
        return tv;
    }

    public static Button button(Context ctx, String label, int bgColor) {
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(rounded(ctx, bgColor, 12, 0));
        b.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 10));
        b.setMinHeight(dp(ctx, 40));
        return b;
    }

    public static EditText input(Context ctx, String hint, boolean multiline) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(MUTED);
        et.setTextColor(TEXT);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        et.setBackground(rounded(ctx, CARD_ALT, 12, BORDER));
        int p = dp(ctx, 12);
        et.setPadding(p, p, p, p);
        if (multiline) {
            et.setSingleLine(false);
            et.setMinLines(4);
            et.setGravity(Gravity.TOP | Gravity.START);
            et.setTypeface(Typeface.MONOSPACE);
        } else {
            et.setSingleLine(true);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 10);
        et.setLayoutParams(lp);
        return et;
    }

    public static View spacer(Context ctx, int heightDp) {
        View v = new View(ctx);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, heightDp)));
        return v;
    }

    public static EditText pinInput(Context ctx) {
        EditText et = input(ctx, "Enter Admin PIN (0808)", false);
        et.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        et.setGravity(Gravity.CENTER);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        return et;
    }
}
