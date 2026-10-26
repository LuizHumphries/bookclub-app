package com.bookclub.app.testing;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import java.io.InputStream;
import java.security.MessageDigest;

/** Separate-UID instrumentation recipient used to prove the FileProvider read grant. */
public final class ShareUriRecipientTestActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String hash = null;
        String error = null;
        try {
            Uri uri = (Uri) getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
            if (uri == null) throw new IllegalStateException("missing URI");
            byte[] bytes;
            try (InputStream input = getContentResolver().openInputStream(uri)) {
                if (input == null) throw new IllegalStateException("URI returned no stream");
                bytes = input.readAllBytes();
            }
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
            StringBuilder value = new StringBuilder(digest.length * 2);
            for (byte item : digest) value.append(String.format("%02x", item & 0xff));
            hash = value.toString();
        } catch (Exception exception) {
            error = exception.toString();
        }
        String proofPreferences = getIntent().getStringExtra("proofPreferences");
        if (proofPreferences != null) {
            getSharedPreferences(proofPreferences, MODE_PRIVATE)
                    .edit()
                    .putString("sha256", hash)
                    .putString("error", error)
                    .commit();
        }
        finish();
    }
}
