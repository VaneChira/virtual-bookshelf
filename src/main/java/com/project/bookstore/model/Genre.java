package com.project.bookstore.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import jakarta.persistence.*;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity(name = "genres")
@Table(name = "genres")
public class Genre {

    @ManyToMany(mappedBy = "genresInBooks", fetch = FetchType.EAGER)
    @JsonIgnoreProperties("genresInBooks")
    Set<Book> booksForGenre;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    // one row per type (case-insensitive in MySQL), backed by a unique index
    @Column(name = "type", unique = true)
    private String type;

    @Column(name = "description")
    private String description;

    @Override
    public String toString() {
        return type.substring(0, 1).toUpperCase() + type.substring(1).toLowerCase();
    }
}
