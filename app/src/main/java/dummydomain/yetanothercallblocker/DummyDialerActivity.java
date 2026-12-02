package dummydomain.yetanothercallblocker;

import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DummyDialerActivity extends AppCompatActivity {

    private static final Logger LOG = LoggerFactory.getLogger(DummyDialerActivity.class);

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = buildForwardIntent(getIntent());
        LOG.info("onCreate() forwarding action: {}", intent != null ? intent.getAction() : null);

        if (intent == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            finish();
            return; // unsupported intent, or not applicable to earlier versions
        }

        ActivityInfo found = null;

        for (ResolveInfo info : getPackageManager()
                .queryIntentActivities(intent, PackageManager.MATCH_ALL)) {
            ActivityInfo activityInfo = info.activityInfo;
            if (activityInfo != null && activityInfo.applicationInfo.enabled
                    && !activityInfo.packageName.equals(BuildConfig.APPLICATION_ID)) {
                LOG.debug("onCreate() found match: {}/{}", activityInfo.packageName, activityInfo.name);
                found = activityInfo;
                break; // should explicitly prefer default dialer (by packageName)?
            }
        }

        if (found != null) {
            intent.setComponent(new ComponentName(found.applicationInfo.packageName, found.name));
            startActivity(intent);
        } else {
            LOG.error("onCreate() didn't find any dialer to launch");
        }

        finish();
    }

    /**
     * This activity is exported (a "Phone app" must handle DIAL), so any app can start it
     * with an arbitrary intent. Never re-send the caller's intent as-is: that would let
     * other apps launch activities - with their extras, flags and URI grants - under this
     * app's identity. Rebuild a minimal VIEW/DIAL intent with at most a tel: URI instead.
     */
    @Nullable
    static Intent buildForwardIntent(@Nullable Intent source) {
        if (source == null) return null;

        String action = source.getAction();
        if (!Intent.ACTION_DIAL.equals(action) && !Intent.ACTION_VIEW.equals(action)) {
            return null;
        }

        Uri data = source.getData();
        if (data != null && !"tel".equals(data.getScheme())) {
            return null;
        }
        if (data == null && Intent.ACTION_VIEW.equals(action)) {
            return null;
        }

        Intent intent = new Intent(action);
        if (data != null) {
            intent.setData(Uri.fromParts("tel", data.getSchemeSpecificPart(), null));
        }
        intent.addCategory(Intent.CATEGORY_DEFAULT);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

}
