package com.siberika.idea.pascal;

import com.intellij.openapi.projectRoots.Sdk;
import com.intellij.openapi.projectRoots.impl.ProjectJdkImpl;
import com.intellij.testFramework.LightProjectDescriptor;
import com.siberika.idea.pascal.sdk.FPCSdkType;
import org.jetbrains.annotations.Nullable;

public class DirectiveTest extends PascalLightCodeInsightFixtureTestCase {

    @Override
    protected String getTestDataPath() {
        return "testData/directive";
    }

    @Override
    protected LightProjectDescriptor getProjectDescriptor() {
        return new PascalProjectDescriptor();
    }

    public void testDirective() {
        myFixture.configureByFiles("compilerDirective.pas");
        CompletionTest.checkCompletionContains(myFixture,
            "$A ", "$A8", "$DEFINE", "$ELSE", "$IFDEF ", "$IFOPT ", "$INCLUDE ", "$INLINE ", "$Q+", "$R-", "$WARN ");
    }

    public void testDefine() {
        myFixture.configureByFiles("define.pas");
        CompletionTest.checkCompletionContains(myFixture, "test1", "test2", "test3");
    }

    private static Sdk mockPascalSdk = createSdk();

    private static Sdk createSdk() {
        return new ProjectJdkImpl("FPC 2.2.0", new FPCSdkType(), "", "2.2.0");
    }

    private static class PascalProjectDescriptor extends LightProjectDescriptor {

        @Nullable
        @Override
        public Sdk getSdk() {
            return mockPascalSdk;
        }
    }

}
