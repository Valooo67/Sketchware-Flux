package com.besome.sketch.editor.manage.library.designsystems;

import android.content.Context;
import android.view.View;

import com.besome.sketch.beans.ProjectLibraryBean;
import com.besome.sketch.editor.manage.library.LibraryItemView;

import pro.sketchware.R;

public class DesignSystemsLibraryItemView extends LibraryItemView {

    public DesignSystemsLibraryItemView(Context context) {
        super(context);
    }

    @Override
    public void setData(ProjectLibraryBean ignored) {
        icon.setImageResource(R.drawable.ic_mtrl_tune);
        title.setText(R.string.design_systems_library_title);
        description.setText(R.string.design_systems_library_description);
        enabled.setVisibility(View.GONE);
    }
}
