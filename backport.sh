git reset HEAD~1
rm ./backport.sh
git cherry-pick 4301a00c1bb9378de38f6a6519a0742c7febc938
echo 'Resolve conflicts and force push this branch.\n\nTo backport translations run: bin/i18n/merge-translations <release-branch>'
