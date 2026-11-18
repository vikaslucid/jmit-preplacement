package com.jmit.preplacement.seed;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jmit.preplacement.domain.CodingProblem;
import com.jmit.preplacement.domain.CodingTestCase;
import com.jmit.preplacement.domain.SeedMarker;
import com.jmit.preplacement.repository.CodingProblemRepository;
import com.jmit.preplacement.repository.CodingTestCaseRepository;
import com.jmit.preplacement.repository.SeedMarkerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.List;

/**
 * Loads the coding problem packs (seed/coding-starter.json, seed/coding-btech.json, made by tools/build_coding_seed.py).
 * Each pack is loaded once: a marker row remembers it, so problems that staff later delete or edit are never brought back,
 * while a new pack in a later release is added to an existing database. A problem whose title already exists is skipped.
 */
@Component
@Order(3)
public class CodingSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CodingSeeder.class);

    record SeedCase(String input, String expected, boolean hidden) { }
    record SeedProblem(String title, String tag, String difficulty, String statement, Integer timeLimitSeconds, List<SeedCase> tests) { }

    static final List<String> PACKS = List.of("starter", "btech");

    private final CodingProblemRepository problems;
    private final CodingTestCaseRepository cases;
    private final SeedMarkerRepository markers;
    private final ObjectMapper mapper;

    public CodingSeeder(CodingProblemRepository problems, CodingTestCaseRepository cases, SeedMarkerRepository markers, ObjectMapper mapper) {
        this.markers = markers;
        this.problems = problems;
        this.cases = cases;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        for (String pack : PACKS) {
            String marker = "coding-" + pack;
            if (markers.existsById(marker)) {
                continue;
            }
            int added = 0;
            try (InputStream in = new ClassPathResource("seed/" + marker + ".json").getInputStream()) {
                List<SeedProblem> seed = mapper.readValue(in, mapper.getTypeFactory().constructCollectionType(List.class, SeedProblem.class));
                for (SeedProblem sp : seed) {
                    if (problems.existsByTitleIgnoreCase(sp.title())) {
                        continue;
                    }
                    CodingProblem p = new CodingProblem();
                    p.setTitle(sp.title());
                    p.setTag(sp.tag());
                    p.setDifficulty(sp.difficulty());
                    p.setStatement(sp.statement());
                    if (sp.timeLimitSeconds() != null) {
                        p.setTimeLimitSeconds(sp.timeLimitSeconds());
                    }
                    problems.save(p);
                    int pos = 0;
                    for (SeedCase sc : sp.tests()) {
                        CodingTestCase c = new CodingTestCase();
                        c.setProblem(p);
                        c.setInput(sc.input());
                        c.setExpected(sc.expected());
                        c.setHidden(sc.hidden());
                        c.setPosition(pos++);
                        cases.save(c);
                    }
                    added++;
                }
            }
            markers.save(new SeedMarker(marker));
            log.info("Coding pack '{}': added {} problems.", pack, added);
        }
    }
}
