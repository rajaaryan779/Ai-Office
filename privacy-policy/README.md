# Privacy policy site

Published at **https://rajaaryan779.github.io/privacy/**
(repo: https://github.com/rajaaryan779/privacy — GitHub Pages, branch `main`, path `/`)

| Page | URL | Used in Play Console for |
|---|---|---|
| `index.html` | https://rajaaryan779.github.io/privacy/ | App content → Privacy policy |
| `delete/index.html` | https://rajaaryan779.github.io/privacy/delete/ | Data safety → data deletion request URL |

## Updating

These files are the source of truth. After editing, push them to the `privacy`
repo — GitHub Pages redeploys in about a minute:

    cd <clone of rajaaryan779/privacy>
    cp "E:/Dad Project/privacy-policy/index.html" index.html
    cp "E:/Dad Project/privacy-policy/delete/index.html" delete/index.html
    git commit -am "Update privacy policy" && git push

Keep the "Last updated" date in `index.html` current whenever the policy changes
materially — Play reviewers check it.
