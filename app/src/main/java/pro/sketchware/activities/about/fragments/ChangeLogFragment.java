package pro.sketchware.activities.about.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import pro.sketchware.activities.about.adapters.ChangeLogAdapter;
import pro.sketchware.activities.about.models.AboutAppViewModel;
import pro.sketchware.databinding.FragmentAboutAppBinding;

public class ChangeLogFragment extends Fragment {
    private FragmentAboutAppBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
            Bundle savedInstanceState) {
        binding = FragmentAboutAppBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AboutAppViewModel data = new ViewModelProvider(requireActivity())
                .get(AboutAppViewModel.class);
        data.getChangelog().observe(getViewLifecycleOwner(), releases -> {
            if (binding == null) return;
            binding.progress.setVisibility(View.GONE);
            boolean empty = releases == null || releases.isEmpty();
            binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.list.setVisibility(empty ? View.GONE : View.VISIBLE);
            if (!empty) binding.list.setAdapter(new ChangeLogAdapter(releases));
            else binding.list.setAdapter(null);
        });
    }

    @Override
    public void onDestroyView() {
        if (binding != null) {
            binding.list.setAdapter(null);
            binding = null;
        }
        super.onDestroyView();
    }
}
