package ru.campus.people;

import java.util.List;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DirectoryService<T extends DirectoryEntry> {
    private final JpaRepository<T, Long> entries;
    private final Supplier<T> factory;

    public record Entry(Long id, String name) {
        static Entry of(DirectoryEntry entity) {
            return new Entry(entity.getId(), entity.getName());
        }
    }

    public List<Entry> list() {
        return entries.findAll(Sort.by("id")).stream().map(Entry::of).toList();
    }

    public Entry get(Long id) {
        return Entry.of(requireEntry(id));
    }

    @Transactional
    public Entry create(String name) {
        T entry = factory.get();
        entry.setName(name.strip());
        return Entry.of(entries.saveAndFlush(entry));
    }

    @Transactional
    public Entry update(Long id, String name) {
        T entry = requireEntry(id);
        entry.setName(name.strip());
        entries.flush();
        return Entry.of(entry);
    }

    @Transactional
    public void delete(Long id) {
        entries.delete(requireEntry(id));
        entries.flush();
    }

    private T requireEntry(Long id) {
        return entries.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Запись справочника не найдена"));
    }
}
