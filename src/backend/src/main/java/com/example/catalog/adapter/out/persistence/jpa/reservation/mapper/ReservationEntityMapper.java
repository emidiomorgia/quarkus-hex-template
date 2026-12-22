package com.example.catalog.adapter.out.persistence.jpa.reservation.mapper;

import com.example.catalog.adapter.out.persistence.jpa.reservation.entity.StockItemEntity;
import com.example.catalog.adapter.out.persistence.jpa.reservation.entity.StockReservationEntity;
import com.example.catalog.domain.reservation.StockItem;
import com.example.catalog.domain.reservation.StockReservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/** Entity JPA &lt;-&gt; aggregati. Verso il dominio si passa da {@code rehydrate}: gli aggregati non hanno setter. */
@Mapper
public interface ReservationEntityMapper {

    default StockItem toDomain(StockItemEntity e) {
        return StockItem.rehydrate(e.getSku(), e.getProductName(), e.getOnHand(), e.getAllocated(),
                e.getCreatedAt(), e.getUpdatedAt());
    }

    default StockReservation toDomain(StockReservationEntity e) {
        return StockReservation.rehydrate(e.getId(), e.getSku(), e.getCustomerCode(), e.getQuantity(), e.getNote(),
                e.getCreatedAt(), e.getUpdatedAt());
    }

    /** La versione e' gestita da Hibernate. */
    @Mapping(target = "version", ignore = true)
    void copyToEntity(StockItem stockItem, @MappingTarget StockItemEntity entity);

    @Mapping(target = "version", ignore = true)
    void copyToEntity(StockReservation reservation, @MappingTarget StockReservationEntity entity);
}
