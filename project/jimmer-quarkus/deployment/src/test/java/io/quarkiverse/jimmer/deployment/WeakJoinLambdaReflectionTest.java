package io.quarkiverse.jimmer.deployment;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.Serializable;
import java.util.Set;

import org.babyfish.jimmer.sql.ast.table.Table;
import org.babyfish.jimmer.sql.ast.table.WeakJoin;
import org.babyfish.jimmer.sql.kt.ast.table.KWeakJoinFun;
import org.junit.jupiter.api.Test;

import io.quarkus.deployment.builditem.nativeimage.LambdaReflectionBuildItem;

class WeakJoinLambdaReflectionTest {

    @Test
    void registersOnlyWeakJoinLambdasWithTheirDeclaringMethodSignatures() throws IOException {
        String owner = getClass().getName();
        Set<LambdaReflectionBuildItem> expected = Set.of(
                LambdaReflectionBuildItem.builder(owner, "javaJoin")
                        .parameterTypes("java.lang.String[]", "int")
                        .interfaces(WeakJoin.class.getName(), JoinMarker.class.getName())
                        .build(),
                LambdaReflectionBuildItem.builder(owner, "kotlinJoin")
                        .interfaces(KWeakJoinFun.class.getName())
                        .build());
        try (var classBytes = getClass().getResourceAsStream("WeakJoinLambdaReflectionTest.class")) {
            assertEquals(expected, JimmerProcessor.weakJoinLambdaRegistrations(classBytes.readAllBytes()));
        }
    }

    private static WeakJoin<Table<Object>, Table<Object>> javaJoin(String[] parts, int index) {
        return (WeakJoin<Table<Object>, Table<Object>> & JoinMarker) (source, target) -> null;
    }

    private static KWeakJoinFun<Object, Object> kotlinJoin() {
        return ctx -> null;
    }

    private static Runnable otherLambda() {
        return (Runnable & Serializable) () -> {};
    }

    private interface JoinMarker {
    }
}
