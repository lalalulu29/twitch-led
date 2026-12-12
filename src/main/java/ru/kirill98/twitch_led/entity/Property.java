package ru.kirill98.twitch_led.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ru.kirill98.twitch_led.enums.PropertyKey;

@Getter
@Setter
@Entity
@Table(name = "property")
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Property {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "property_id_seq")
    @SequenceGenerator(name = "property_id_seq", sequenceName = "property_id_seq", allocationSize = 1)
    private Integer id;

    @Column(name = "key")
    @Enumerated(EnumType.STRING)
    private PropertyKey key;

    @Column(name = "value")
    private String value;

    @Column(name = "description")
    private String description;
}
