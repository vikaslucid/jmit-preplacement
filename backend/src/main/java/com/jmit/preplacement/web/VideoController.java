package com.jmit.preplacement.web;

import com.jmit.preplacement.dto.VideoDtos.*;
import com.jmit.preplacement.service.VideoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Reading videos needs a login (any role). Adding and deleting live under /api/faculty/**, which
 * SecurityConfig already limits to faculty.
 */
@RestController
@RequestMapping("/api")
public class VideoController {

    private final VideoService service;

    public VideoController(VideoService service) {
        this.service = service;
    }

    @GetMapping("/videos")
    public List<VideoView> all() {
        return service.listAll();
    }

    @GetMapping("/topics/{topicId}/videos")
    public List<VideoView> forTopic(@PathVariable Long topicId) {
        return service.listForTopic(topicId);
    }

    @PostMapping("/faculty/videos")
    @ResponseStatus(HttpStatus.CREATED)
    public VideoView add(@Valid @RequestBody VideoInput in) {
        return service.add(in);
    }

    @DeleteMapping("/faculty/videos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        service.remove(id);
    }
}
