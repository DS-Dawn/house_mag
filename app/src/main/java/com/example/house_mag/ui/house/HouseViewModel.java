package com.example.house_mag.ui.house;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class HouseViewModel extends ViewModel {

    private final MutableLiveData<String> mText;

    public HouseViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("This is house fragment");
    }

    public LiveData<String> getText() {
        return mText;
    }
}