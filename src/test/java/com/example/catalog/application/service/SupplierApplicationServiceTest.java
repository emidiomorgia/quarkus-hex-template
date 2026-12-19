package com.example.catalog.application.service;

import com.example.catalog.application.command.CreateSupplierCommand;
import com.example.catalog.application.command.DeleteSupplierCommand;
import com.example.catalog.application.command.PatchSupplierCommand;
import com.example.catalog.application.command.ReplaceSupplierCommand;
import com.example.catalog.application.dto.SupplierResult;
import com.example.catalog.application.mapper.SupplierCommandMapper;
import com.example.catalog.application.mapper.SupplierResultMapper;
import com.example.catalog.application.pagination.PageResult;
import com.example.catalog.application.pagination.SortDirection;
import com.example.catalog.application.query.GetSupplierByIdQuery;
import com.example.catalog.application.query.SearchSuppliersQuery;
import com.example.catalog.domain.exception.DuplicateSupplierCodeException;
import com.example.catalog.domain.exception.SupplierNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test dell'application service dei fornitori: nessun container, nessun MongoDB,
 * nessun mock framework. Stessa impostazione di {@link ProductApplicationServiceTest}.
 */
class SupplierApplicationServiceTest {

    private static final Instant T0 = Instant.parse("2026-01-01T10:00:00Z");

    private InMemorySupplierRepository repository;
    private MutableClock clock;
    private SupplierApplicationService service;

    @BeforeEach
    void setUp() {
        repository = new InMemorySupplierRepository();
        clock = new MutableClock(T0);
        service = new SupplierApplicationService(
                repository,
                Mappers.getMapper(SupplierCommandMapper.class),
                Mappers.getMapper(SupplierResultMapper.class),
                clock);
    }

    private SupplierResult createSample(String code, String name, String country, List<String> categories,
                                        boolean active) {
        return service.create(new CreateSupplierCommand(
                code, name, code.toLowerCase() + "@example.com", country, categories, active));
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void assigns_id_and_timestamps() {
            SupplierResult result = createSample("SUP-1", "Periferiche Srl", "IT", List.of("peripherals"), true);

            assertNotNull(result.id());
            assertEquals("SUP-1", result.code());
            assertEquals(List.of("peripherals"), result.categories());
            assertEquals(T0, result.createdAt());
            assertEquals(T0, result.updatedAt());
            assertEquals(1, repository.size());
        }

        @Test
        void rejects_duplicate_code() {
            createSample("SUP-1", "Periferiche Srl", "IT", List.of(), true);

            var ex = assertThrows(DuplicateSupplierCodeException.class,
                    () -> createSample("SUP-1", "Altro", "FR", List.of(), true));
            assertEquals("SUP-1", ex.getCode());
            assertEquals(1, repository.size());
        }
    }

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returns_existing_supplier() {
            String id = createSample("SUP-1", "Periferiche Srl", "IT", List.of(), true).id();

            assertEquals("Periferiche Srl", service.getById(new GetSupplierByIdQuery(id)).name());
        }

        @Test
        void throws_when_missing() {
            assertThrows(SupplierNotFoundException.class, () -> service.getById(new GetSupplierByIdQuery("nope")));
        }
    }

    @Nested
    @DisplayName("replace (PUT)")
    class Replace {

        @Test
        void overwrites_all_fields_and_updates_timestamp() {
            String id = createSample("SUP-1", "Periferiche Srl", "IT", List.of("peripherals", "audio"), true).id();
            Instant t1 = T0.plusSeconds(60);
            clock.set(t1);

            SupplierResult result = service.replace(new ReplaceSupplierCommand(
                    id, "SUP-1B", "Periferiche Spa", "new@example.com", "FR", List.of(), false));

            assertEquals("SUP-1B", result.code());
            assertEquals("Periferiche Spa", result.name());
            assertEquals("new@example.com", result.email());
            assertEquals("FR", result.country());
            assertTrue(result.categories().isEmpty());
            assertFalse(result.active());
            assertEquals(T0, result.createdAt());
            assertEquals(t1, result.updatedAt());
        }

        @Test
        void keeping_own_code_is_allowed() {
            String id = createSample("SUP-1", "Periferiche Srl", "IT", List.of(), true).id();

            SupplierResult result = service.replace(new ReplaceSupplierCommand(
                    id, "SUP-1", "Nuovo nome", "a@example.com", "IT", List.of(), true));

            assertEquals("Nuovo nome", result.name());
        }

        @Test
        void rejects_code_of_another_supplier() {
            createSample("SUP-1", "Primo", "IT", List.of(), true);
            String id2 = createSample("SUP-2", "Secondo", "IT", List.of(), true).id();

            assertThrows(DuplicateSupplierCodeException.class, () -> service.replace(new ReplaceSupplierCommand(
                    id2, "SUP-1", "Secondo", "b@example.com", "IT", List.of(), true)));
        }

        @Test
        void throws_when_missing() {
            assertThrows(SupplierNotFoundException.class, () -> service.replace(new ReplaceSupplierCommand(
                    "nope", "X", "X", "x@example.com", "IT", List.of(), true)));
        }
    }

    @Nested
    @DisplayName("patch (PATCH)")
    class Patch {

        @Test
        void changes_only_provided_fields() {
            SupplierResult original = createSample("SUP-1", "Periferiche Srl", "IT", List.of("audio"), true);
            clock.set(T0.plusSeconds(5));

            SupplierResult result = service.patch(new PatchSupplierCommand(
                    original.id(), null, null, null, "DE", null, false));

            assertEquals(original.code(), result.code());
            assertEquals(original.name(), result.name());
            assertEquals(original.email(), result.email());
            assertEquals(List.of("audio"), result.categories());
            assertEquals("DE", result.country());
            assertFalse(result.active());
            assertEquals(T0.plusSeconds(5), result.updatedAt());
        }

        @Test
        void categories_replace_the_whole_list() {
            String id = createSample("SUP-1", "Periferiche Srl", "IT", List.of("audio", "video"), true).id();

            SupplierResult result = service.patch(new PatchSupplierCommand(
                    id, null, null, null, null, List.of("office"), null));

            assertEquals(List.of("office"), result.categories());
        }

        @Test
        void rejects_code_of_another_supplier() {
            createSample("SUP-1", "Primo", "IT", List.of(), true);
            String id2 = createSample("SUP-2", "Secondo", "IT", List.of(), true).id();

            assertThrows(DuplicateSupplierCodeException.class, () -> service.patch(new PatchSupplierCommand(
                    id2, "SUP-1", null, null, null, null, null)));
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void removes_supplier() {
            String id = createSample("SUP-1", "Periferiche Srl", "IT", List.of(), true).id();

            service.delete(new DeleteSupplierCommand(id));

            assertEquals(0, repository.size());
        }

        @Test
        void throws_when_missing() {
            assertThrows(SupplierNotFoundException.class, () -> service.delete(new DeleteSupplierCommand("nope")));
        }
    }

    @Nested
    @DisplayName("search")
    class Search {

        @BeforeEach
        void seed() {
            createSample("A-1", "Periferiche Nord", "IT", List.of("peripherals", "audio"), true);
            createSample("A-2", "Periferiche Sud", "IT", List.of("peripherals"), true);
            createSample("A-3", "Audio France", "FR", List.of("audio"), true);
            createSample("A-4", "Periferiche Vecchie", "IT", List.of("peripherals"), false);
        }

        @Test
        void filters_by_name_country_category_and_active() {
            PageResult<SupplierResult> page = service.search(new SearchSuppliersQuery(
                    "PERIFERICHE", "IT", "peripherals", true, 0, 20, "name", SortDirection.DESC));

            assertEquals(2, page.totalElements());
            assertEquals("A-2", page.content().get(0).code());
            assertEquals("A-1", page.content().get(1).code());
        }

        @Test
        void category_matches_any_element_of_the_list() {
            PageResult<SupplierResult> page = service.search(new SearchSuppliersQuery(
                    null, null, "audio", null, 0, 20, "code", SortDirection.ASC));

            assertEquals(List.of("A-1", "A-3"), page.content().stream().map(SupplierResult::code).toList());
        }

        @Test
        void paginates() {
            PageResult<SupplierResult> page = service.search(new SearchSuppliersQuery(
                    null, null, null, null, 1, 3, "code", SortDirection.ASC));

            assertEquals(4, page.totalElements());
            assertEquals(2, page.totalPages());
            assertEquals("A-4", page.content().get(0).code());
        }

        @Test
        void empty_result() {
            PageResult<SupplierResult> page = service.search(new SearchSuppliersQuery(
                    "inesistente", null, null, null, 0, 20, "name", SortDirection.ASC));

            assertTrue(page.content().isEmpty());
            assertEquals(0, page.totalPages());
        }
    }
}
