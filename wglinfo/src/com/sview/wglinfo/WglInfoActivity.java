/**
 * Copyright © Kirill Gavrilov, 2026
 *
 * This code is licensed under MIT license (see LICENSE.txt for details).
 */
package com.sview.wglinfo;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.widget.ScrollView;
import android.widget.TextView;
import android.os.Bundle;

/**
 * wglinfo Android launcher.
 * Runs the info tool and shows the report as a scrollable text.
 */
public class WglInfoActivity extends Activity {

    /**
     * Scroll container letting the text view handle drags while the text selection is active.
     */
    private static class SelectableScroll extends ScrollView {

        /** Set the text view whose selection drags should bypass the scrolling. */
        public void setTextView(TextView theTextView) {
            myTextView = theTextView;
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent theEvent) {
            if (myTextView != null && myTextView.hasSelection()) {
                return false; // selection is active - drags extend the selection
            }
            return super.onInterceptTouchEvent(theEvent);
        }

        public SelectableScroll(Context theContext) {
            super(theContext);
        }

        private TextView myTextView;

    }

    @Override
    public void onCreate(Bundle theSavedInstanceState) {
        super.onCreate(theSavedInstanceState);

        myTextView = new TextView(this);
        myTextView.setTextIsSelectable(true);
        myTextView.setTypeface(Typeface.MONOSPACE);
        myTextView.setText("wglinfo loading...");

        myScrollView = new SelectableScroll(this);
        myScrollView.setTextView(myTextView);
        myScrollView.addView(myTextView,
            new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT,
                                        ScrollView.LayoutParams.WRAP_CONTENT));
        setContentView(myScrollView);

        StringBuilder anErrors = new StringBuilder();
        if (!loadNatives(anErrors)) {
            // native library is unavailable - show error message (like sView CrashReportActivity)
            myTextView.setText("wglinfo failure:\n" + anErrors);
            return;
        }

        // the tool takes a while - collect the report in background thread
        new Thread(new Runnable() { public void run() {
            final String aReport = runInfo();
            runOnUiThread(new Runnable() { public void run() {
                myTextView.setText(aReport);
            }});
        }}).start();
    }

    /**
     * Auxiliary method to load native libraries.
     */
    private boolean loadNatives(StringBuilder theErrors) {
        // load C++ runtime first (when the shared STL is packaged into apk)
        try {
            System.loadLibrary("c++_shared");
        } catch(java.lang.UnsatisfiedLinkError theError) {
        } catch(SecurityException theError) {
        }
        try {
            System.loadLibrary("wglinfo");
            return true;
        } catch(java.lang.UnsatisfiedLinkError theError) {
            theErrors.append("Error: native library \"wglinfo\" is unavailable:\n  " + theError.getMessage() + "\n");
            return false;
        } catch(SecurityException theError) {
            theErrors.append("Error: native library \"wglinfo\" can not be loaded for security reasons:\n  " + theError.getMessage() + "\n");
            return false;
        }
    }

    /**
     * Native implementation running the info tool
     * and returning stdout/stderr output as a string.
     */
    private static native String runInfo();

    private TextView         myTextView;
    private SelectableScroll myScrollView;

}
