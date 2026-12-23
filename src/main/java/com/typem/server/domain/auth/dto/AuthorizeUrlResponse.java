package com.typem.server.domain.auth.dto;

/** 프론트는 state를 저장해 두고, DataGSM에서 돌아왔을 때 받은 값과 같은지 비교한다. */
public record AuthorizeUrlResponse(String url, String state) {}
