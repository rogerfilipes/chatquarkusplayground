package com.rogerfilipes.messagerouter;

import io.quarkus.test.common.TestResourceScope;
import io.quarkus.test.common.WithTestResource;

@WithTestResource(value = RedisTestResource.class, scope = TestResourceScope.GLOBAL)
final class GlobalTestResources {
}
