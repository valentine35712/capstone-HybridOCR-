package me.valentine.hybridocr;

import androidx.test.espresso.Espresso;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;

@RunWith(AndroidJUnit4.class)
public class MainActivityTest {

    @Rule
    public ActivityScenarioRule<MainActivity> activityRule = new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void testGalleryButtonDisplayed() {
        Espresso.onView(withId(R.id.galleryButton)).check(matches(isDisplayed()));
    }

    @Test
    public void testCameraButtonDisplayed() {
        Espresso.onView(withId(R.id.captureButton)).check(matches(isDisplayed()));
    }

    @Test
    public void testShareButtonDisplayed() {
        Espresso.onView(withId(R.id.shareButton)).check(matches(isDisplayed()));
    }

    @Test
    public void testProgressBarInitiallyGone() {
        Espresso.onView(withId(R.id.progressIndicator)).check(matches(ViewMatchers.withEffectiveVisibility(ViewMatchers.Visibility.GONE)));
    }

    @Test
    public void testResultTextInitiallyEmpty() {
        Espresso.onView(withId(R.id.resultEditText)).check(matches(ViewMatchers.withText("")));
    }
}
