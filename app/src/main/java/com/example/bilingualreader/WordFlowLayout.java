package com.example.bilingualreader;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/**
 * Простой flow-макет: дети располагаются по строкам слева направо
 * и переносятся на новую строку при нехватке места.
 */
public class WordFlowLayout extends ViewGroup {

    private final int hGap;
    private final int vGap;

    public WordFlowLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;
        hGap = Math.round(10 * density);
        vGap = Math.round(6 * density);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec)
                - getPaddingLeft() - getPaddingRight();

        int x = 0;
        int y = 0;
        int rowHeight = 0;
        int maxWidth = 0;

        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;
            child.measure(
                    MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));

            int w = child.getMeasuredWidth();
            int h = child.getMeasuredHeight();

            if (x > 0 && x + w > width) {
                y += rowHeight + vGap;
                x = 0;
                rowHeight = 0;
            }
            x += w;
            if (x > maxWidth) maxWidth = x;
            if (h > rowHeight) rowHeight = h;
        }
        int totalHeight = y + rowHeight + getPaddingTop() + getPaddingBottom();

        setMeasuredDimension(
                resolveSize(maxWidth + getPaddingLeft() + getPaddingRight(), widthMeasureSpec),
                resolveSize(totalHeight, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l - getPaddingLeft() - getPaddingRight();

        int x = getPaddingLeft();
        int y = getPaddingTop();
        int rowHeight = 0;

        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child.getVisibility() == GONE) continue;

            int w = child.getMeasuredWidth();
            int h = child.getMeasuredHeight();

            if (x > getPaddingLeft() && x + w > width + getPaddingLeft()) {
                x = getPaddingLeft();
                y += rowHeight + vGap;
                rowHeight = 0;
            }
            child.layout(x, y, x + w, y + h);
            x += w + hGap;
            if (h > rowHeight) rowHeight = h;
        }
    }
}