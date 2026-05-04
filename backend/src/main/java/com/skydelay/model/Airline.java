package com.skydelay.model;

import jakarta.persistence.*;

@Entity
@Table(name = "airlines", indexes = {
        @Index(name = "idx_airlines_iata", columnList = "iata", unique = true)
})
public class Airline {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 3, unique = true)
    private String iata;        // p.ej. "IB"

    @Column(nullable = false, length = 4)
    private String icao;        // p.ej. "IBE"

    @Column(nullable = false, length = 120)
    private String name;        // "Iberia"

    public Airline() { }

    public Airline(String iata, String icao, String name) {
        this.iata = iata;
        this.icao = icao;
        this.name = name;
    }

    public Long getId() { return id; }
    public String getIata() { return iata; }
    public String getIcao() { return icao; }
    public String getName() { return name; }

    public void setId(Long id) { this.id = id; }
    public void setIata(String iata) { this.iata = iata; }
    public void setIcao(String icao) { this.icao = icao; }
    public void setName(String name) { this.name = name; }
}
