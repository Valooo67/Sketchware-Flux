package pro.sketchware.activities.about.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import mod.hey.studios.util.Helper;
import pro.sketchware.R;
import pro.sketchware.activities.about.adapters.CommitAdapter;
import pro.sketchware.activities.about.models.AboutAppViewModel;
import pro.sketchware.activities.about.models.AboutResponseModel;
import pro.sketchware.databinding.FragmentBetaChangesBinding;
import pro.sketchware.utility.Network;
import pro.sketchware.utility.SketchwareUtil;

public class BetaChangesFragment extends Fragment {

    private FragmentBetaChangesBinding binding;
    private AboutAppViewModel aboutAppData;
    private CommitAdapter adapter;

    private int nextPage = 1;
    private boolean isLoading = false;
    private boolean hasMore = true;

    private static final int COMMITS_PER_PAGE = 100;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentBetaChangesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (binding != null) {
            binding.list.setAdapter(null);
        }
        binding = null;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        aboutAppData = new ViewModelProvider(requireActivity()).get(AboutAppViewModel.class);

        adapter = new CommitAdapter(aboutAppData);
        ArrayList<AboutResponseModel.CommitDetails> cached =
                aboutAppData.getCommitDetailsList().getValue();
        if (cached != null && !cached.isEmpty()) {
            adapter.setItems(new ArrayList<>(cached));
            nextPage = cached.size() / COMMITS_PER_PAGE + 1;
            hasMore = cached.size() % COMMITS_PER_PAGE == 0;
            binding.progress.setVisibility(View.GONE);
            binding.list.setVisibility(View.VISIBLE);
        } else {
            binding.progress.setVisibility(View.VISIBLE);
            binding.list.setVisibility(View.GONE);
        }
        binding.empty.setVisibility(View.GONE);
        binding.list.setAdapter(adapter);

        aboutAppData.getCommitDetailsList().observe(getViewLifecycleOwner(), commitDetailsArrayList -> {
            if (commitDetailsArrayList != null) {
                adapter.hideLoading();
                adapter.setItems(commitDetailsArrayList);
                binding.progress.setVisibility(View.GONE);
                boolean empty = commitDetailsArrayList.isEmpty();
                binding.empty.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.list.setVisibility(empty ? View.GONE : View.VISIBLE);
                if (empty) {
                    binding.empty.setText(R.string.flux_commits_empty);
                    binding.empty.setOnClickListener(null);
                }
            }
        });

        binding.list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                if (dy > 0 && hasMore && !recyclerView.canScrollVertically(1) && !isLoading) {
                    adapter.showLoading();
                    loadCommitData(nextPage);
                }
            }
        });

        loadCommitData(nextPage);
    }

    private void loadCommitData(int page) {
        if (isLoading || !hasMore || binding == null || adapter == null) return;

        isLoading = true;

        String commitsUrl = String.format(Helper.getResString(R.string.link_github_commits_url),
                COMMITS_PER_PAGE,
                page);

        Map<String, String> headers = new HashMap<>();
        headers.put("Accept", "application/vnd.github+json");
        headers.put("User-Agent", "Sketchware-Flux-Android");
        new Network().get(commitsUrl, headers, response -> {
            isLoading = false;
            if (binding == null || adapter == null) return;
            adapter.hideLoading();

            try {
                if (response == null) {
                    showRequestError();
                    SketchwareUtil.toastError(Helper.getResString(R.string.github_api_error_message));
                    return;
                }
                AboutResponseModel.CommitDetails[] commitDetailsArray =
                        new Gson().fromJson(response, AboutResponseModel.CommitDetails[].class);
                if (commitDetailsArray == null || commitDetailsArray.length == 0) {
                    hasMore = false;
                    ArrayList<AboutResponseModel.CommitDetails> current =
                            aboutAppData.getCommitDetailsList().getValue();
                    if (current == null || current.isEmpty()) showEmptyState();
                    return;
                }

                ArrayList<AboutResponseModel.CommitDetails> existing =
                        aboutAppData.getCommitDetailsList().getValue();
                if (existing == null) existing = new ArrayList<>();
                existing = new ArrayList<>(existing);
                existing.addAll(Arrays.asList(commitDetailsArray));
                aboutAppData.setCommitDetailsList(existing);
                nextPage++;
                if (commitDetailsArray.length < COMMITS_PER_PAGE) hasMore = false;
            } catch (Exception e) {
                showRequestError();
                SketchwareUtil.toastError(Helper.getResString(R.string.github_api_error_message));
            }
        });
    }

    private void showEmptyState() {
        if (binding == null) return;
        binding.progress.setVisibility(View.GONE);
        binding.list.setVisibility(View.GONE);
        binding.empty.setText(R.string.flux_commits_empty);
        binding.empty.setOnClickListener(null);
        binding.empty.setVisibility(View.VISIBLE);
    }

    private void showRequestError() {
        if (binding == null) return;
        ArrayList<AboutResponseModel.CommitDetails> current =
                aboutAppData.getCommitDetailsList().getValue();
        if (current != null && !current.isEmpty()) return;
        binding.progress.setVisibility(View.GONE);
        binding.list.setVisibility(View.GONE);
        binding.empty.setText(R.string.github_api_error_message);
        binding.empty.setOnClickListener(v -> {
            if (isLoading || !hasMore) return;
            binding.empty.setVisibility(View.GONE);
            binding.progress.setVisibility(View.VISIBLE);
            loadCommitData(nextPage);
        });
        binding.empty.setVisibility(View.VISIBLE);
    }
}
