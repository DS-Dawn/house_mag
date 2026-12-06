package com.example.house_mag.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ToolUtils {
    public static String getNowDate(){
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
        return dateFormat.format(new Date());
    }

    public static String monthTranslation(String date){
        String[] split = date.split("-");
        return split[0] + "年" + split[1] + "月";
    }
}
