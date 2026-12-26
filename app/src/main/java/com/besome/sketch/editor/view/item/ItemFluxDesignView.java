package com.besome.sketch.editor.view.item;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;

import androidx.appcompat.widget.AppCompatTextView;

import com.besome.sketch.beans.ViewBean;
import com.besome.sketch.editor.view.ItemView;

import a.a.a.wB;

/**
 * Editor-canvas representation of a real Compose design-system widget.
 * The generated project XML uses the matching FluxDesignComposeView class;
 * this TextView exists only so the existing visual editor can select and move it.
 */
public class ItemFluxDesignView extends AppCompatTextView implements ItemView {
    private ViewBean viewBean;
    private boolean selected;
    private boolean fixed;
    private final Paint selectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float densityUnit;

    public ItemFluxDesignView(Context context) {
        super(context);
        densityUnit = wB.a(context, 1.0f);
        selectionPaint.setColor(0x9599d5d0);
        setGravity(Gravity.CENTER_VERTICAL);
        setText("Design component");
        setTextSize(14);
        setMinHeight(Math.round(44 * densityUnit));
        setPadding(Math.round(12 * densityUnit), Math.round(8 * densityUnit),
                Math.round(12 * densityUnit), Math.round(8 * densityUnit));
        setFocusable(false);
        setDrawingCacheEnabled(true);
    }

    @Override public ViewBean getBean() { return viewBean; }
    @Override public void setBean(ViewBean bean) { viewBean = bean; }
    @Override public boolean getFixed() { return fixed; }
    @Override public void setFixed(boolean value) { fixed = value; }
    @Override public void setSelection(boolean value) {
        selected = value;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (selected) {
            canvas.drawRect(0, 0, getMeasuredWidth(), getMeasuredHeight(), selectionPaint);
        }
        super.onDraw(canvas);
    }

    @Override
    public void setPadding(int left, int top, int right, int bottom) {
        super.setPadding(Math.round(left * densityUnit), Math.round(top * densityUnit),
                Math.round(right * densityUnit), Math.round(bottom * densityUnit));
    }
}
