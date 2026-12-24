package pro.sketchware.activities.about;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.google.android.material.tabs.TabLayoutMediator;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import pro.sketchware.R;
import pro.sketchware.activities.about.fragments.BetaChangesFragment;
import pro.sketchware.activities.about.fragments.ChangeLogFragment;
import pro.sketchware.activities.about.models.AboutAppViewModel;
import pro.sketchware.activities.about.models.AboutResponseModel;
import pro.sketchware.databinding.ActivityAboutAppBinding;
import pro.sketchware.lib.base.BaseAppCompatActivity;
import pro.sketchware.utility.Network;

public class AboutActivity extends com.besome.sketch.lib.base.BaseAppCompatActivity {

    private static final String RELEASES_CACHE = "flux_releases_json";
    private static final String RELEASES_URL = "https://api.github.com/repos/Valooo67/Sketchware-Flux/releases?per_page=100";

    private final Network network = new Network();
    private ActivityAboutAppBinding binding;
    private AboutAppViewModel aboutAppData;
    private SharedPreferences sharedPref;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        enableEdgeToEdgeNoContrast();
        super.onCreate(savedInstanceState);

        binding = ActivityAboutAppBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        aboutAppData = new androidx.lifecycle.ViewModelProvider(this)
                .get(AboutAppViewModel.class);
        sharedPref = getSharedPreferences("FluxUpdates", MODE_PRIVATE);

        binding.viewPager.setOffscreenPageLimit(2);
        binding.viewPager.setAdapter(new AboutAdapter(this));
        String[] tabTitles = {
                getString(R.string.about_changelog_title),
                getString(R.string.about_beta_changes_title)
        };
        new TabLayoutMediator(binding.tabLayout, binding.viewPager,
                (tab, position) -> tab.setText(tabTitles[position])).attach();

        String selected = getIntent().getStringExtra("select");
        if ("betaChanges".equals(selected)) {
            binding.viewPager.setCurrentItem(1, false);
        } else {
            binding.viewPager.setCurrentItem(0, false);
        }
        loadReleaseData();
    }

    private void loadReleaseData() {
        String cached = sharedPref.getString(RELEASES_CACHE, null);
        if (cached != null) {
            ArrayList<AboutResponseModel.ChangeLogs> cachedReleases = parseReleases(cached);
            if (cachedReleases != null) aboutAppData.setChangelog(cachedReleases);
        }

        Map<String, String> headers = new HashMap<>();
        headers.put("Accept", "application/vnd.github+json");
        headers.put("User-Agent", "Sketchware-Flux-Android");
        network.get(RELEASES_URL, headers, response -> {
            ArrayList<AboutResponseModel.ChangeLogs> releases =
                    response == null ? null : parseReleases(response);
            if (releases != null) {
                sharedPref.edit().putString(RELEASES_CACHE, response).apply();
                aboutAppData.setChangelog(releases);
            }
        });
    }

    private ArrayList<AboutResponseModel.ChangeLogs> parseReleases(String json) {
        try {
            JSONArray array = new JSONArray(json);
            ArrayList<AboutResponseModel.ChangeLogs> releases = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject release = array.optJSONObject(i);
                if (release == null || release.optBoolean("draft", false)) continue;

                String title = release.optString("name", "").trim();
                String tag = release.optString("tag_name", "").trim();
                if (title.isEmpty()) title = tag;
                String description = release.optString("body", "");
                long publishedAt = parseReleaseDate(release.optString("published_at", ""));
                String normalizedTag = tag.toLowerCase(Locale.ROOT);
                boolean beta = release.optBoolean("prerelease", false)
                        || normalizedTag.contains("beta")
                        || normalizedTag.contains("alpha")
                        || normalizedTag.contains("rc");
                releases.add(new AboutResponseModel.ChangeLogs(
                        title, description, publishedAt, beta, !title.isEmpty()));
            }
            return releases;
        } catch (Exception ignored) {
            return null;
        }
    }

    private long parseReleaseDate(String value) {
        if (value == null || value.isEmpty()) return 0L;
        try {
            SimpleDateFormat parser =
                    new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            parser.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date date = parser.parse(value);
            return date == null ? 0L : date.getTime();
        } catch (Exception ignored) {
            return 0L;
        }
    }

    public static class AboutAdapter extends FragmentStateAdapter {
        public AboutAdapter(@NonNull androidx.fragment.app.FragmentActivity activity) {
            super(activity);
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            return position == 0 ? new ChangeLogFragment() : new BetaChangesFragment();
        }

        @Override
        public int getItemCount() {
            return 2;
        }
    }
}
