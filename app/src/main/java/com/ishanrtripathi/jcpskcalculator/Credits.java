package com.ishanrtripathi.jcpskcalculator;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class Credits extends AppCompatActivity {

    private static final String WHATSAPP_PHONE = "919415687328";
    private static final String WHATSAPP_DEFAULT_TEXT = "Hi Sandip ji, I want to enquire!";
    private static final String MAPS_URL_SS = "https://www.google.com/maps/dir//27.130804,83.575623/@26.7911168,83.3912832,14z?entry=ttu&g_ep=EgoyMDI2MTIwMS4wIKXMDSoASAFQAw%3D%3D";
    private static final String MAPS_URL_RSP = "https://www.google.com/maps/dir//25.545502,85.179405/@26.7911168,83.3912832,14z?entry=ttu&g_ep=EgoyMDI2MTIwMS4wIKXMDSoASAFQAw%3D%3D";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_credits);

        TextView btnBack = findViewById(R.id.btnCreditsBack);
        btnBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        TextView tvAppVersion = findViewById(R.id.tvAppVersion);
        tvAppVersion.setText("v" + BuildConfig.VERSION_NAME);

        View rowOfficeSs = findViewById(R.id.rowOfficeSs);
        rowOfficeSs.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(MAPS_URL_SS)));
            }
        });

        View rowOfficeRsp = findViewById(R.id.rowOfficeRsp);
        rowOfficeRsp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(MAPS_URL_RSP)));
            }
        });

        View btnContactWhatsApp = findViewById(R.id.btnContactWhatsApp);
        btnContactWhatsApp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String url = "https://wa.me/" + WHATSAPP_PHONE + "?text=" + Uri.encode(WHATSAPP_DEFAULT_TEXT);
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                try {
                    startActivity(intent);
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(Credits.this, "WhatsApp is not installed on this device.", Toast.LENGTH_LONG).show();
                }
            }
        });

        View website = findViewById(R.id.websiteButton);
        View linkedin = findViewById(R.id.linkedinButton);
        Button shareApp = findViewById(R.id.shareButton);
        Button updateApp = findViewById(R.id.updateButton);

        website.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://ishanr.com")));
            }
        });

        linkedin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://www.linkedin.com/in/ishanr/")));
            }
        });

        shareApp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                String message = "*Download the best app for cement sheet calculation !!*\n\n"
                        + "Download *Sheet Calculator* for free\n\n"
                        + "*https://play.google.com/store/apps/details?id=com.ishanrtripathi.jcpskcalculator*";
                shareIntent.putExtra(Intent.EXTRA_TEXT, message);
                startActivity(Intent.createChooser(shareIntent, "Share app via"));
            }
        });

        updateApp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=com.ishanrtripathi.jcpskcalculator")));
            }
        });
    }
}
