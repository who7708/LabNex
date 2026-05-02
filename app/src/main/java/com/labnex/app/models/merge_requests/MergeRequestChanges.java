package com.labnex.app.models.merge_requests;

import com.google.gson.annotations.SerializedName;
import com.labnex.app.models.commits.Diff;

import java.io.Serializable;
import java.util.List;

/**
 * Model for Merge Request Changes API response
 *
 * @author mmarif
 */
public class MergeRequestChanges implements Serializable {

    @SerializedName("changes")
    private List<Diff> changes;

    @SerializedName("overflow")
    private boolean overflow;

    public List<Diff> getChanges() {
        return changes;
    }

    public boolean isOverflow() {
        return overflow;
    }
}
