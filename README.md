# Bitbucket References Plugin for IntelliJ Platform #

This is a plugin for [IntelliJ IDEA Platform](https://www.jetbrains.com/idea/plugins/) that adds following actions for projects hosted on Bitbucket or Stash:

* copy Bitbucket/Stash link to the selected file or selected lines in the file
* open selected file or selected lines in the file in Bitbucket/Stash in your Browser
* open selected commit in Bitbucket/Stash in your Browser

Plugin uses project's VCS settings (supports both Git and Mercurial) to build links to the Bitbucket/Stash repository.


## Development

To build the plugin you will need:

* [set up IntelliJ Platform SDK](http://www.jetbrains.org/intellij/sdk/docs/basics/getting_started/setting_up_environment.html)
* download and open directory with the project in IDEA

To run unit tests you will need Mockito library, to set it up:

* go to `File -> Project Structure`, select `Project Settings -> Libraries`
* press `+` above the (empty) list, select `From Maven...`
* a dialog will appear -- search for `mockito-all`, select any 1.10 version
* enable `Download to` checkbox, by default it downloads jar to `/lib` subdirectory which is already in `.gitignore`

To run the plugin:

* go to `Run -> Edit configurations...`
* add new `Plugin` configuration and give it desired name