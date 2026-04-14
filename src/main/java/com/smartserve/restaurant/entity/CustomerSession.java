package com.smartserve.restaurant.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "customer_sessions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String phone;

    private String tableNumber;

    private String sessionToken;

    private Boolean active;

    @ManyToOne
    @JoinColumn(name = "restaurant_id")
    private Restaurant restaurant;
}
