package com.typem.server.domain.major.repository;

import com.typem.server.domain.major.entity.Major;
import com.typem.server.domain.major.entity.Track;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MajorRepository extends JpaRepository<Major, String> {

    List<Major> findAllByOrderBySortOrderAsc();

    List<Major> findAllByTrackOrderBySortOrderAsc(Track track);
}
