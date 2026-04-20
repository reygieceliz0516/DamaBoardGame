package com.reygieceliz.damaboardgame;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        View startScreen = findViewById(R.id.startScreen);
        DamaView damaView = findViewById(R.id.damaView);
        Button btnStart = findViewById(R.id.btnStart);

        btnStart.setOnClickListener(v -> {
            startScreen.animate()
                    .alpha(0f)
                    .setDuration(500)
                    .withEndAction(() -> {
                        startScreen.setVisibility(View.GONE);
                        damaView.setVisibility(View.VISIBLE);
                        damaView.setAlpha(0f);
                        damaView.animate()
                                .alpha(1f)
                                .setDuration(500)
                                .withEndAction(() -> {
                                    damaView.startGame();
                                })
                                .start();
                    })
                    .start();
        });
    }
}