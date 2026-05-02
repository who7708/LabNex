package com.labnex.app.viewmodels;

import android.app.Activity;
import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.labnex.app.R;
import com.labnex.app.adapters.MergeRequestDiffsAdapter;
import com.labnex.app.clients.RetrofitClient;
import com.labnex.app.databinding.BottomSheetMergeRequestDiffsBinding;
import com.labnex.app.helpers.Snackbar;
import com.labnex.app.models.commits.Diff;
import com.labnex.app.models.merge_requests.MergeRequestChanges;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * ViewModel for Merge Request Diffs
 *
 * @author mmarif
 */
public class MergeRequestDiffsViewModel extends ViewModel {

    private MutableLiveData<List<Diff>> mutableList;

    public LiveData<List<Diff>> getMergeRequestDiffs(
            Context ctx,
            int projectId,
            int mergeRequestIid,
            int resultLimit,
            int page,
            Activity activity,
            BottomSheetMergeRequestDiffsBinding binding) {

        mutableList = new MutableLiveData<>();
        loadInitialList(ctx, projectId, mergeRequestIid, resultLimit, page, activity, binding);

        return mutableList;
    }

    public void loadInitialList(
            Context ctx,
            int projectId,
            int mergeRequestIid,
            int resultLimit,
            int page,
            Activity activity,
            BottomSheetMergeRequestDiffsBinding binding) {

        Call<MergeRequestChanges> call =
                RetrofitClient.getApiInterface(ctx)
                        .getMergeRequestChanges(projectId, mergeRequestIid);

        call.enqueue(
                new Callback<>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<MergeRequestChanges> call,
                            @NonNull Response<MergeRequestChanges> response) {

                        if (response.isSuccessful()) {
                            MergeRequestChanges changes = response.body();
                            if (changes != null && changes.getChanges() != null) {
                                mutableList.postValue(changes.getChanges());
                            }
                        } else if (response.code() == 401) {

                            binding.progressBar.setVisibility(View.GONE);
                            Snackbar.info(
                                    ctx, binding.getRoot(), ctx.getString(R.string.not_authorized));
                        } else if (response.code() == 403) {

                            binding.progressBar.setVisibility(View.GONE);
                            Snackbar.info(
                                    ctx,
                                    binding.getRoot(),
                                    ctx.getString(R.string.access_forbidden_403));
                        } else {

                            binding.progressBar.setVisibility(View.GONE);
                            Snackbar.info(
                                    ctx, binding.getRoot(), ctx.getString(R.string.generic_error));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<MergeRequestChanges> call, @NonNull Throwable t) {

                        binding.progressBar.setVisibility(View.GONE);
                        Snackbar.info(
                                ctx,
                                binding.getRoot(),
                                ctx.getString(R.string.generic_server_response_error));
                    }
                });
    }

    public void loadMore(
            Context ctx,
            int projectId,
            int mergeRequestIid,
            int resultLimit,
            int page,
            MergeRequestDiffsAdapter adapter,
            Activity activity,
            BottomSheetMergeRequestDiffsBinding binding) {

        Call<MergeRequestChanges> call =
                RetrofitClient.getApiInterface(ctx)
                        .getMergeRequestChanges(projectId, mergeRequestIid);

        call.enqueue(
                new Callback<>() {

                    @Override
                    public void onResponse(
                            @NonNull Call<MergeRequestChanges> call,
                            @NonNull Response<MergeRequestChanges> response) {

                        if (response.isSuccessful()) {
                            MergeRequestChanges changes = response.body();
                            if (changes != null && changes.getChanges() != null) {
                                List<Diff> list = mutableList.getValue();
                                if (list != null) {
                                    list.addAll(changes.getChanges());
                                    adapter.updateList(list);
                                }
                            } else {
                                adapter.setMoreDataAvailable(false);
                            }
                        } else if (response.code() == 401) {

                            binding.progressBar.setVisibility(View.GONE);
                            Snackbar.info(
                                    ctx, binding.getRoot(), ctx.getString(R.string.not_authorized));
                        } else if (response.code() == 403) {

                            binding.progressBar.setVisibility(View.GONE);
                            Snackbar.info(
                                    ctx,
                                    binding.getRoot(),
                                    ctx.getString(R.string.access_forbidden_403));
                        } else {

                            binding.progressBar.setVisibility(View.GONE);
                            Snackbar.info(
                                    ctx, binding.getRoot(), ctx.getString(R.string.generic_error));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<MergeRequestChanges> call, @NonNull Throwable t) {

                        binding.progressBar.setVisibility(View.GONE);
                        Snackbar.info(
                                ctx,
                                binding.getRoot(),
                                ctx.getString(R.string.generic_server_response_error));
                    }
                });
    }
}
