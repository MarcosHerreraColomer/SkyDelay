package com.skydelay.model;

import jakarta.persistence.*;

@Entity
@Table(name = "airports", indexes = {
        @Index(name = "idx_airports_iata", columnList = "iata", unique = true)
})
public class Airport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 3, unique = true)
    private String iata;            // p.ej. "MAD"

    @Column(nullable = false, length = 4)
    private String icao;            // p.ej. "LEMD"

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(nullable = false, length = 60)
    private String country;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    public Airport() { }

    public Airport(String iata, String icao, String name, String city, String country,
                   double latitude, double longitude) {
        this.iata = iata;
        this.icao = icao;
        this.name = name;
        this.city = city;
        this.country = country;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public Long getId() { return id; }
    public String getIata() { return iata; }
    public String getIcao() { return icao; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getCountry() { return country; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    public void setId(Long id) { this.id = id; }
    public void setIata(String iata) { this.iata = iata; }
    public void setIcao(String icao) { this.icao = icao; }
    public void setName(String name) { this.name = name; }
    public void setCity(String city) { this.city = city; }
    public void setCountry(String country) { this.country = country; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
}
