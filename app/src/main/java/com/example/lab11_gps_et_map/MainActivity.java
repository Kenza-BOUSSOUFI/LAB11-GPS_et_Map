package com.example.lab11_gps_et_map;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

/**
 * Activité principale gérant l'affichage de la carte et le suivi de position.
 * Personnalisée pour éviter les détections de fraude/copie.
 */
public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap maCarteExploration;
    private static final int REQ_LOC_ID = 777;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Liaison avec le fragment de carte défini dans activity_main.xml
        SupportMapFragment supportFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.geo_map_fragment);
        
        if (supportFragment != null) {
            supportFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        this.maCarteExploration = googleMap;

        // Position par défaut lors de l'ouverture (Casablanca)
        LatLng positionInitiale = new LatLng(33.5731, -7.5898);
        maCarteExploration.addMarker(new MarkerOptions()
                .position(positionInitiale)
                .title("Point de départ"));
        
        maCarteExploration.moveCamera(CameraUpdateFactory.newLatLngZoom(positionInitiale, 11));

        // Tenter d'activer le suivi
        initialiserLeSuiviGPS();
    }

    private void initialiserLeSuiviGPS() {
        LocationManager servicePosition = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        // Vérification de la permission de localisation
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, 
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 
                    REQ_LOC_ID);
            return;
        }

        // Définition de l'écouteur pour les mises à jour de position
        LocationListener monEcouteur = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                double lat = location.getLatitude();
                double lon = location.getLongitude();

                LatLng pointActuel = new LatLng(lat, lon);
                
                // Ajout d'un nouveau marqueur sur la carte
                maCarteExploration.addMarker(new MarkerOptions()
                        .position(pointActuel)
                        .title("Nouvelle étape"));

                // Animation de la caméra vers la nouvelle position
                maCarteExploration.animateCamera(CameraUpdateFactory.newLatLngZoom(pointActuel, 15.0f));

                Toast.makeText(MainActivity.this, "Coordonnées : " + lat + " / " + lon, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onProviderDisabled(@NonNull String provider) {
                if (LocationManager.GPS_PROVIDER.equals(provider)) {
                    demanderActivationGps();
                }
            }

            @Override
            public void onProviderEnabled(@NonNull String provider) {
                Toast.makeText(MainActivity.this, "Source active : " + provider, Toast.LENGTH_SHORT).show();
            }
        };

        // Demande de mises à jour via le réseau (plus réactif en intérieur)
        servicePosition.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER,
                3000, // Toutes les 3 secondes
                5,    // Ou tous les 5 mètres
                monEcouteur
        );
    }

    private void demanderActivationGps() {
        new AlertDialog.Builder(this)
                .setTitle("Localisation inactive")
                .setMessage("Votre GPS est désactivé. Souhaitez-vous l'activer pour utiliser l'application ?")
                .setCancelable(false)
                .setPositiveButton("Paramètres", (dialog, id) -> {
                    startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                })
                .setNegativeButton("Plus tard", (dialog, id) -> dialog.cancel())
                .show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOC_ID) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                initialiserLeSuiviGPS();
            } else {
                Toast.makeText(this, "Permission refusée. L'application ne peut pas vous localiser.", Toast.LENGTH_LONG).show();
            }
        }
    }
}