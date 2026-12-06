package com.example.house_mag;

import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;

import com.example.house_mag.sql.DatabaseHelper;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.example.house_mag.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

//        deleteDatabase("my_house_database.db");

        // 创建 DatabaseHelper 实例
        DatabaseHelper dbHelper = new DatabaseHelper(this);
        // 获取可写的数据库实例
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.close();

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        BottomNavigationView navView = findViewById(R.id.nav_view);
        // Passing each menu ID as a set of Ids because each
        // menu should be considered as top level destinations.
        AppBarConfiguration appBarConfiguration = new AppBarConfiguration.Builder(
                R.id.home, R.id.house)
                .build();
        NavController navController = getNavController();
        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
        NavigationUI.setupWithNavController(binding.navView, navController);
    }

    /**
     * activity_main.xml 里用的是 FragmentContainerView，
     * 直接 Navigation.findNavController(activity, id) 会拿到容器 View 而不是 NavHost，
     * 所以这里通过 NavHostFragment 拿 NavController。
     */
    private NavController getNavController() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment_activity_main);
        if (navHostFragment == null) {
            throw new IllegalStateException("NavHostFragment not found, check activity_main.xml");
        }
        return navHostFragment.getNavController();
    }

}