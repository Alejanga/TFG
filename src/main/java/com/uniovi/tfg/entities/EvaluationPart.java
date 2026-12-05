package com.uniovi.tfg.entities;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "evaluation_part")
public class EvaluationPart {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "criteria_id")
    private EvaluationCriteria criteria;

    private int position;

    @Column(length = 100, nullable = false)
    private String name;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weight;

    @Column(precision = 4, scale = 2)
    private BigDecimal minimum;

    private boolean keepFromOrdinary;

    @Column(precision = 4, scale = 2)
    private BigDecimal keepThreshold;

    // Se guardan en el orden del formulario, que es el de las actividades
    @OneToMany(mappedBy = "part", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<CriteriaItem> items = new ArrayList<>();

    public EvaluationPart() {
    }

    public EvaluationPart(EvaluationCriteria criteria, int position, String name,
            BigDecimal weight, BigDecimal minimum) {
        this.criteria = criteria;
        this.position = position;
        this.name = name;
        this.weight = weight;
        this.minimum = minimum;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public EvaluationCriteria getCriteria() {
        return criteria;
    }

    public void setCriteria(EvaluationCriteria criteria) {
        this.criteria = criteria;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public BigDecimal getMinimum() {
        return minimum;
    }

    public void setMinimum(BigDecimal minimum) {
        this.minimum = minimum;
    }

    public boolean isKeepFromOrdinary() {
        return keepFromOrdinary;
    }

    public void setKeepFromOrdinary(boolean keepFromOrdinary) {
        this.keepFromOrdinary = keepFromOrdinary;
    }

    public BigDecimal getKeepThreshold() {
        return keepThreshold;
    }

    public void setKeepThreshold(BigDecimal keepThreshold) {
        this.keepThreshold = keepThreshold;
    }

    public List<CriteriaItem> getItems() {
        return items;
    }

    public void setItems(List<CriteriaItem> items) {
        this.items = items;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        EvaluationPart other = (EvaluationPart) obj;
        if (id == null) {
            if (other.id != null) {
                return false;
            }
        } else if (!id.equals(other.id)) {
            return false;
        }
        return true;
    }

}
