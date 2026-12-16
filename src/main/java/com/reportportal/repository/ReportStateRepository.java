package com.reportportal.repository;

import com.reportportal.domain.PublicationModels.Store;

/** Atomic configuration/publication persistence. One state owner per active application instance. */
public interface ReportStateRepository {
    Store loadState() throws Exception;
    void saveState(Store previous, Store next) throws Exception;
}
