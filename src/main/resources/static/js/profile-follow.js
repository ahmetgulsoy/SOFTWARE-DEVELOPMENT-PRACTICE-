const followButton = document.querySelector('[data-follow-url]');

if (followButton) {
    const followerCount = document.querySelector('[data-follower-count]');
    const message = document.querySelector('[data-follow-message]');

    followButton.addEventListener('click', async () => {
        followButton.disabled = true;
        message.textContent = '';
        try {
            const response = await fetch(followButton.dataset.followUrl, {
                method: followButton.dataset.following === 'true' ? 'DELETE' : 'POST',
                headers: {
                    Accept: 'application/json',
                    [followButton.dataset.csrfHeader]: followButton.dataset.csrfToken
                }
            });
            if (response.redirected) {
                window.location.assign(response.url);
                return;
            }
            if (!response.ok) {
                throw new Error('Follow request failed');
            }
            const result = await response.json();
            followButton.dataset.following = String(result.following);
            followButton.textContent = result.following ? 'Unfollow' : 'Follow';
            followerCount.textContent = result.followerCount;
        } catch {
            message.textContent = 'Could not update your follow status. Please try again.';
        } finally {
            followButton.disabled = false;
        }
    });
}
