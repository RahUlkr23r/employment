package com.example.demo.mapper;

import com.example.demo.dto.AttendanceLogDTO;
import com.example.demo.entity.AttendanceLog;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AttendanceMapper {

    @Mapping(source = "worker.id", target = "workerId")
    @Mapping(source = "worker.name", target = "workerName")
    @Mapping(source = "site.id", target = "siteId")
    @Mapping(source = "site.siteName", target = "siteName")
    AttendanceLogDTO toDto(AttendanceLog log);
}
