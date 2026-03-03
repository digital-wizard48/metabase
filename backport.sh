git reset HEAD~1
rm ./backport.sh
git cherry-pick 0a05ffd76a898e4fd5632802192bf9ec0d270458
echo 'Resolve conflicts and force push this branch.\n\nTo backport translations run: bin/i18n/merge-translations <release-branch>'
