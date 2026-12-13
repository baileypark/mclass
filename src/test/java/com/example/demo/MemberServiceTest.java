package com.example.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class MemberServiceTest {

    @Autowired
    MemberService memberService;

    @Test
    @DisplayName("회원을 등록하면 목록에서 조회된다")
    void saveAndFindAll() {
        // given
        Member member = Member.builder()
                .name("홍길동")
                .email("hong@test.com")
                .build();

        // when
        memberService.save(member);
        List<Member> members = memberService.findAll();

        // then
        assertEquals(1, members.size());
        assertEquals("홍길동", members.get(0).getName());
    }
}