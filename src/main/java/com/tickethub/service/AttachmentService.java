package com.tickethub.service;

import com.tickethub.dto.response.AttachmentResponse;
import com.tickethub.security.AuthenticatedUser;
import org.springframework.web.multipart.MultipartFile;

public interface AttachmentService {

    AttachmentResponse upload(Long ticketId, MultipartFile file, AuthenticatedUser actor);

    AttachmentStore.Stored download(Long ticketId, Long attachmentId, AuthenticatedUser actor);
}
